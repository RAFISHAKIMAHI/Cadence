#![forbid(unsafe_code)]

use crate::db::{normalize_path_key, now_ms};
use crate::models::ExtractedTrack;
use lofty::config::ParseOptions;
use lofty::file::{AudioFile, TaggedFileExt};
use lofty::probe::Probe;
use lofty::tag::{Accessor, ItemKey};
use sha2::{Digest, Sha256};
use std::path::Path;
use std::time::UNIX_EPOCH;

pub const SUPPORTED_EXTENSIONS: &[&str] = &[
    "mp3", "flac", "wav", "m4a", "aac", "alac", "ogg", "opus", "aiff", "aif", "wv", "wma", "mp4",
];

pub fn is_supported_audio_file(path: &Path) -> bool {
    path.extension()
        .and_then(|e| e.to_str())
        .map(|ext| {
            let lower = ext.to_ascii_lowercase();
            SUPPORTED_EXTENSIONS.contains(&lower.as_str())
        })
        .unwrap_or(false)
}

pub fn track_id_for_path(path: &str) -> String {
    let key = normalize_path_key(path);
    let mut hasher = Sha256::new();
    hasher.update(key.as_bytes());
    hex::encode(&hasher.finalize()[..16])
}

pub fn file_modified_ms(meta: &std::fs::Metadata) -> i64 {
    meta.modified()
        .ok()
        .and_then(|t| t.duration_since(UNIX_EPOCH).ok())
        .map(|d| d.as_millis() as i64)
        .unwrap_or(0)
}

fn parse_gain_db(raw: &str) -> Option<f64> {
    let cleaned = raw
        .trim()
        .to_lowercase()
        .replace("db", "")
        .replace(',', ".");
    cleaned
        .trim()
        .split_whitespace()
        .next()
        .and_then(|tok| tok.parse::<f64>().ok())
        .filter(|v| v.is_finite() && *v > -60.0 && *v < 60.0)
}

fn parse_peak(raw: &str) -> Option<f64> {
    raw.trim()
        .replace(',', ".")
        .parse::<f64>()
        .ok()
        .filter(|v| v.is_finite() && *v >= 0.0 && *v <= 4.0)
}

pub fn looks_like_synced_lrc(text: &str) -> bool {
    text.lines().any(|line| {
        let b = line.trim_start().as_bytes();
        b.len() >= 8
            && b[0] == b'['
            && b[1].is_ascii_digit()
            && b[2].is_ascii_digit()
            && b[3] == b':'
            && b[4].is_ascii_digit()
            && b[5].is_ascii_digit()
    })
}

pub fn load_sidecar_lyrics(audio_path: &Path) -> Option<(String, bool)> {
    for ext in ["lrc", "txt"] {
        let candidate = audio_path.with_extension(ext);
        if candidate.is_file() {
            if let Ok(text) = std::fs::read_to_string(&candidate) {
                let trimmed = text.trim();
                if !trimmed.is_empty() {
                    let synced = ext == "lrc" || looks_like_synced_lrc(trimmed);
                    return Some((text, synced));
                }
            }
        }
    }
    None
}

fn cache_artwork_bytes(bytes: &[u8], cache_dir: &Path) -> Option<String> {
    if bytes.is_empty() {
        return None;
    }
    let mut hasher = Sha256::new();
    hasher.update(bytes);
    let hash = hex::encode(&hasher.finalize()[..16]);
    let target = cache_dir.join(format!("{hash}.jpg"));
    if target.is_file() {
        return Some(target.to_string_lossy().into_owned());
    }
    let _ = std::fs::create_dir_all(cache_dir);
    match image::load_from_memory(bytes) {
        Ok(img) => {
            let resized = if img.width() > 800 || img.height() > 800 {
                img.thumbnail(800, 800)
            } else {
                img
            };
            let rgb = resized.to_rgb8();
            if rgb.save_with_format(&target, image::ImageFormat::Jpeg).is_ok() {
                return Some(target.to_string_lossy().into_owned());
            }
            None
        }
        Err(_) => None,
    }
}

fn find_folder_cover(parent_dir: &Path, cache_dir: &Path) -> Option<String> {
    const NAMES: &[&str] = &[
        "cover.jpg",
        "cover.jpeg",
        "cover.png",
        "cover.webp",
        "folder.jpg",
        "folder.jpeg",
        "folder.png",
        "front.jpg",
        "front.png",
        "album.jpg",
        "album.png",
    ];
    let entries = std::fs::read_dir(parent_dir).ok()?;
    for entry in entries.flatten() {
        let fname = entry.file_name().to_string_lossy().to_lowercase();
        if NAMES.contains(&fname.as_str()) {
            if let Ok(bytes) = std::fs::read(entry.path()) {
                if let Some(cached) = cache_artwork_bytes(&bytes, cache_dir) {
                    return Some(cached);
                }
            }
        }
    }
    None
}

pub fn extract_track_metadata(path: &Path, artwork_cache_dir: &Path) -> Option<ExtractedTrack> {
    let meta = std::fs::metadata(path).ok()?;
    if !meta.is_file() {
        return None;
    }

    let file_path = path.to_string_lossy().into_owned();
    let parent_path = path.parent().unwrap_or_else(|| Path::new(""));
    let parent_dir = parent_path.to_string_lossy().into_owned();
    let file_size = meta.len() as i64;
    let modified_ms = file_modified_ms(&meta);
    let fallback_title = path
        .file_stem()
        .and_then(|s| s.to_str())
        .filter(|s| !s.is_empty())
        .unwrap_or("Unknown Track")
        .to_string();
    let fallback_album = parent_path
        .file_name()
        .and_then(|s| s.to_str())
        .filter(|s| !s.is_empty())
        .unwrap_or("Unknown Album")
        .to_string();
    let codec_fallback = path
        .extension()
        .and_then(|e| e.to_str())
        .unwrap_or("")
        .to_ascii_uppercase();

    let mut title = fallback_title;
    let mut artist = "Unknown Artist".to_string();
    let mut album_artist = String::new();
    let mut album = fallback_album;
    let mut genre = String::new();
    let mut track_number = None;
    let mut disc_number = None;
    let mut year = None;
    let mut duration_ms = 0i64;
    let mut bitrate_kbps = None;
    let mut sample_rate_hz = None;
    let mut bit_depth = None;
    let mut channels = None;
    let mut artwork_path = None;
    let mut replaygain_track_db = None;
    let mut replaygain_track_peak = None;
    let mut replaygain_album_db = None;
    let mut replaygain_album_peak = None;
    let mut lyrics_text: Option<String> = None;
    let mut is_synced_lyrics = false;

    let probe_result = Probe::open(path)
        .ok()
        .and_then(|p| p.options(ParseOptions::new().parsing_mode(lofty::config::ParsingMode::Relaxed)).read().ok());

    if let Some(tagged) = probe_result {
        let props = tagged.properties();
        duration_ms = props.duration().as_millis() as i64;
        bitrate_kbps = props.audio_bitrate().map(|b| b as i64);
        sample_rate_hz = props.sample_rate().map(|r| r as i64);
        bit_depth = props.bit_depth().map(|d| d as i64);
        channels = props.channels().map(|c| c as i64);

        if let Some(tag) = tagged.primary_tag().or_else(|| tagged.first_tag()) {
            if let Some(v) = tag.title().filter(|s| !s.trim().is_empty()) {
                title = v.trim().to_string();
            }
            if let Some(v) = tag.artist().filter(|s| !s.trim().is_empty()) {
                artist = v.trim().to_string();
            }
            if let Some(v) = tag.album().filter(|s| !s.trim().is_empty()) {
                album = v.trim().to_string();
            }
            if let Some(v) = tag.genre().filter(|s| !s.trim().is_empty()) {
                genre = v.trim().to_string();
            }
            if let Some(v) = tag.get_string(&ItemKey::AlbumArtist).filter(|s| !s.trim().is_empty()) {
                album_artist = v.trim().to_string();
            }
            track_number = tag.track().map(|n| n as i64);
            disc_number = tag.disk().map(|n| n as i64);
            year = tag.year().map(|y| y as i64);

            if let Some(raw) = tag.get_string(&ItemKey::ReplayGainTrackGain) {
                replaygain_track_db = parse_gain_db(raw);
            }
            if let Some(raw) = tag.get_string(&ItemKey::ReplayGainTrackPeak) {
                replaygain_track_peak = parse_peak(raw);
            }
            if let Some(raw) = tag.get_string(&ItemKey::ReplayGainAlbumGain) {
                replaygain_album_db = parse_gain_db(raw);
            }
            if let Some(raw) = tag.get_string(&ItemKey::ReplayGainAlbumPeak) {
                replaygain_album_peak = parse_peak(raw);
            }
            if let Some(raw) = tag.get_string(&ItemKey::Lyrics).filter(|s| !s.trim().is_empty()) {
                is_synced_lyrics = looks_like_synced_lrc(raw);
                lyrics_text = Some(raw.to_string());
            }

            if let Some(pic) = tag.pictures().first() {
                artwork_path = cache_artwork_bytes(pic.data(), artwork_cache_dir);
            }
        }
    }

    if album_artist.trim().is_empty() {
        album_artist = artist.clone();
    }
    if artwork_path.is_none() {
        artwork_path = find_folder_cover(parent_path, artwork_cache_dir);
    }
    if lyrics_text.is_none() {
        if let Some((text, synced)) = load_sidecar_lyrics(path) {
            lyrics_text = Some(text);
            is_synced_lyrics = synced;
        }
    }

    Some(ExtractedTrack {
        id: track_id_for_path(&file_path),
        title,
        artist,
        album_artist,
        album,
        genre,
        track_number,
        disc_number,
        year,
        duration_ms,
        file_path,
        parent_dir,
        file_size,
        modified_ms,
        date_added_ms: now_ms(),
        codec: codec_fallback,
        bitrate_kbps,
        sample_rate_hz,
        bit_depth,
        channels,
        artwork_path,
        replaygain_track_db,
        replaygain_track_peak,
        replaygain_album_db,
        replaygain_album_peak,
        lyrics_text,
        is_synced_lyrics,
    })
}
