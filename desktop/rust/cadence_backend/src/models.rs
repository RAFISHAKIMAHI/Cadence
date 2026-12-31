#![forbid(unsafe_code)]

use serde::{Deserialize, Serialize};

#[derive(Debug, Clone, Serialize, Deserialize)]
pub struct BackendConfig {
    pub data_dir: String,
    pub artwork_cache_dir: Option<String>,
    #[serde(default = "default_true")]
    pub enable_watcher: bool,
}

fn default_true() -> bool {
    true
}

#[derive(Debug, Clone, Serialize, Deserialize)]
pub struct Song {
    pub id: String,
    pub title: String,
    pub artist: String,
    pub album_artist: String,
    pub album: String,
    pub genre: String,
    pub track_number: Option<i64>,
    pub disc_number: Option<i64>,
    pub year: Option<i64>,
    pub duration_ms: i64,
    pub file_path: String,
    pub parent_dir: String,
    pub file_size: i64,
    pub modified_ms: i64,
    pub date_added_ms: i64,
    pub codec: String,
    pub bitrate_kbps: Option<i64>,
    pub sample_rate_hz: Option<i64>,
    pub bit_depth: Option<i64>,
    pub channels: Option<i64>,
    pub artwork_path: Option<String>,
    pub replaygain_track_db: Option<f64>,
    pub replaygain_track_peak: Option<f64>,
    pub replaygain_album_db: Option<f64>,
    pub replaygain_album_peak: Option<f64>,
    pub has_lyrics: bool,
    pub is_favorite: bool,
    pub play_count: i64,
    pub last_played_ms: i64,
}

#[derive(Debug, Clone, Serialize, Deserialize)]
pub struct AlbumSummary {
    pub name: String,
    pub artist: String,
    pub year: Option<i64>,
    pub song_count: i64,
    pub total_duration_ms: i64,
    pub artwork_path: Option<String>,
    pub date_added_ms: i64,
    pub play_count: i64,
}

#[derive(Debug, Clone, Serialize, Deserialize)]
pub struct ArtistSummary {
    pub name: String,
    pub song_count: i64,
    pub album_count: i64,
    pub total_duration_ms: i64,
    pub artwork_path: Option<String>,
    pub play_count: i64,
}

#[derive(Debug, Clone, Serialize, Deserialize)]
pub struct ArtistDetail {
    pub artist: ArtistSummary,
    pub albums: Vec<AlbumSummary>,
    pub songs: Vec<Song>,
}

#[derive(Debug, Clone, Serialize, Deserialize)]
pub struct GenreSummary {
    pub name: String,
    pub song_count: i64,
    pub artwork_path: Option<String>,
}

#[derive(Debug, Clone, Serialize, Deserialize)]
pub struct FolderSummary {
    pub path: String,
    pub name: String,
    pub song_count: i64,
    pub artwork_path: Option<String>,
    pub is_watched_root: bool,
}

#[derive(Debug, Clone, Serialize, Deserialize)]
pub struct WatchedFolder {
    pub path: String,
    pub added_at_ms: i64,
    pub enabled: bool,
    pub exists: bool,
    pub song_count: i64,
}

#[derive(Debug, Clone, Serialize, Deserialize)]
pub struct PlaylistSummary {
    pub id: String,
    pub name: String,
    pub created_at_ms: i64,
    pub last_modified_ms: i64,
    pub cover_color_argb: Option<i64>,
    pub song_count: i64,
    pub total_duration_ms: i64,
    pub cover_art_paths: Vec<String>,
    pub song_ids: Vec<String>,
}

#[derive(Debug, Clone, Serialize, Deserialize)]
pub struct LyricsResult {
    pub song_id: String,
    pub lyrics_text: Option<String>,
    pub is_synced: bool,
    pub source: String,
}

#[derive(Debug, Clone, Serialize, Deserialize)]
pub struct LibrarySummary {
    pub song_count: i64,
    pub album_count: i64,
    pub artist_count: i64,
    pub playlist_count: i64,
    pub favorite_count: i64,
    pub watched_folder_count: i64,
    pub total_duration_ms: i64,
}

#[derive(Debug, Clone, Serialize, Deserialize)]
pub struct ListeningStats {
    pub total_plays: i64,
    pub total_listen_ms: i64,
    pub unique_songs_played: i64,
    pub library: LibrarySummary,
    pub top_songs: Vec<Song>,
    pub top_albums: Vec<AlbumSummary>,
    pub top_artists: Vec<ArtistSummary>,
    pub recently_played: Vec<Song>,
}

#[derive(Debug, Clone, Serialize, Deserialize)]
pub struct MixesSnapshot {
    pub time_of_day_songs: Vec<Song>,
    pub rediscover_songs: Vec<Song>,
    pub your_mix_songs: Vec<Song>,
}

#[derive(Debug, Clone, Serialize, Deserialize)]
pub struct SearchResults {
    pub query: String,
    pub songs: Vec<Song>,
    pub albums: Vec<AlbumSummary>,
    pub artists: Vec<ArtistSummary>,
    pub playlists: Vec<PlaylistSummary>,
}

#[derive(Debug, Clone, Serialize, Deserialize)]
pub struct PlaybackSession {
    pub queue_song_ids: Vec<String>,
    pub current_index: i64,
    pub position_ms: i64,
    pub shuffle: bool,
    pub repeat_mode: String,
}

#[derive(Debug, Clone, Serialize, Deserialize, Default)]
pub struct ScanProgress {
    pub scanning: bool,
    pub scanned_files: u64,
    pub total_files: u64,
    pub added_or_updated: u64,
    pub skipped_unchanged: u64,
    pub removed_missing: u64,
    pub errors: u64,
    pub current_path: String,
    pub last_completed_ms: Option<i64>,
    pub last_error: Option<String>,
}

#[derive(Debug, Clone, Serialize, Deserialize)]
#[serde(tag = "type", rename_all = "snake_case")]
pub enum BackendEvent {
    ScanProgress { progress: ScanProgress },
    LibraryChanged { reason: String },
    WatcherError { message: String },
}

#[derive(Debug, Clone)]
pub struct ExtractedTrack {
    pub id: String,
    pub title: String,
    pub artist: String,
    pub album_artist: String,
    pub album: String,
    pub genre: String,
    pub track_number: Option<i64>,
    pub disc_number: Option<i64>,
    pub year: Option<i64>,
    pub duration_ms: i64,
    pub file_path: String,
    pub parent_dir: String,
    pub file_size: i64,
    pub modified_ms: i64,
    pub date_added_ms: i64,
    pub codec: String,
    pub bitrate_kbps: Option<i64>,
    pub sample_rate_hz: Option<i64>,
    pub bit_depth: Option<i64>,
    pub channels: Option<i64>,
    pub artwork_path: Option<String>,
    pub replaygain_track_db: Option<f64>,
    pub replaygain_track_peak: Option<f64>,
    pub replaygain_album_db: Option<f64>,
    pub replaygain_album_peak: Option<f64>,
    pub lyrics_text: Option<String>,
    pub is_synced_lyrics: bool,
}

#[derive(Debug, thiserror::Error)]
pub enum BackendError {
    #[error("Database error: {0}")]
    Database(#[from] rusqlite::Error),
    #[error("IO error: {0}")]
    Io(#[from] std::io::Error),
    #[error("JSON error: {0}")]
    Json(#[from] serde_json::Error),
    #[error("Invalid argument: {0}")]
    InvalidArgument(String),
    #[error("Not found: {0}")]
    NotFound(String),
    #[error("Backend not initialized")]
    NotInitialized,
    #[error("{0}")]
    Other(String),
}
