#![forbid(unsafe_code)]

use crate::models::{
    AlbumSummary, ArtistDetail, ArtistSummary, BackendError, ExtractedTrack, FolderSummary,
    GenreSummary, LibrarySummary, ListeningStats, LyricsResult, MixesSnapshot, PlaybackSession,
    PlaylistSummary, SearchResults, Song, WatchedFolder,
};
use rusqlite::{params, Connection, OptionalExtension};
use std::collections::{HashMap, HashSet};
use std::path::Path;
use std::time::{SystemTime, UNIX_EPOCH};

pub fn now_ms() -> i64 {
    SystemTime::now()
        .duration_since(UNIX_EPOCH)
        .map(|d| d.as_millis() as i64)
        .unwrap_or(0)
}

pub fn normalize_path_key(path: &str) -> String {
    let trimmed = path.trim().replace('\\', "/");
    if cfg!(windows) {
        trimmed.to_lowercase()
    } else {
        trimmed
    }
}

pub struct Database {
    conn: Connection,
}

impl Database {
    pub fn open(db_path: &Path) -> Result<Self, BackendError> {
        if let Some(parent) = db_path.parent() {
            std::fs::create_dir_all(parent)?;
        }
        let conn = Connection::open(db_path)?;
        conn.execute_batch(
            "
            PRAGMA journal_mode = WAL;
            PRAGMA synchronous = NORMAL;
            PRAGMA foreign_keys = ON;
            PRAGMA temp_store = MEMORY;

            CREATE TABLE IF NOT EXISTS songs (
                id TEXT PRIMARY KEY,
                title TEXT NOT NULL,
                artist TEXT NOT NULL,
                album_artist TEXT NOT NULL,
                album TEXT NOT NULL,
                genre TEXT NOT NULL,
                track_number INTEGER,
                disc_number INTEGER,
                year INTEGER,
                duration_ms INTEGER NOT NULL DEFAULT 0,
                file_path TEXT NOT NULL UNIQUE,
                file_path_key TEXT NOT NULL UNIQUE,
                parent_dir TEXT NOT NULL,
                file_size INTEGER NOT NULL DEFAULT 0,
                modified_ms INTEGER NOT NULL DEFAULT 0,
                date_added_ms INTEGER NOT NULL DEFAULT 0,
                codec TEXT NOT NULL DEFAULT '',
                bitrate_kbps INTEGER,
                sample_rate_hz INTEGER,
                bit_depth INTEGER,
                channels INTEGER,
                artwork_path TEXT,
                replaygain_track_db REAL,
                replaygain_track_peak REAL,
                replaygain_album_db REAL,
                replaygain_album_peak REAL,
                lyrics_text TEXT,
                is_synced_lyrics INTEGER NOT NULL DEFAULT 0
            );

            CREATE INDEX IF NOT EXISTS idx_songs_album ON songs(album, album_artist);
            CREATE INDEX IF NOT EXISTS idx_songs_artist ON songs(artist);
            CREATE INDEX IF NOT EXISTS idx_songs_genre ON songs(genre);
            CREATE INDEX IF NOT EXISTS idx_songs_parent ON songs(parent_dir);
            CREATE INDEX IF NOT EXISTS idx_songs_date_added ON songs(date_added_ms DESC);

            CREATE VIRTUAL TABLE IF NOT EXISTS songs_fts USING fts5(
                song_id UNINDEXED,
                title,
                artist,
                album,
                genre
            );

            CREATE TABLE IF NOT EXISTS playlists (
                id TEXT PRIMARY KEY,
                name TEXT NOT NULL,
                created_at_ms INTEGER NOT NULL,
                last_modified_ms INTEGER NOT NULL,
                cover_color_argb INTEGER
            );

            CREATE TABLE IF NOT EXISTS playlist_songs (
                playlist_id TEXT NOT NULL,
                song_id TEXT NOT NULL,
                position INTEGER NOT NULL,
                PRIMARY KEY (playlist_id, song_id),
                FOREIGN KEY (playlist_id) REFERENCES playlists(id) ON DELETE CASCADE,
                FOREIGN KEY (song_id) REFERENCES songs(id) ON DELETE CASCADE
            );

            CREATE TABLE IF NOT EXISTS favorites (
                song_id TEXT PRIMARY KEY,
                added_at_ms INTEGER NOT NULL,
                FOREIGN KEY (song_id) REFERENCES songs(id) ON DELETE CASCADE
            );

            CREATE TABLE IF NOT EXISTS song_engagements (
                song_id TEXT PRIMARY KEY,
                play_count INTEGER NOT NULL DEFAULT 0,
                total_play_duration_ms INTEGER NOT NULL DEFAULT 0,
                last_played_ms INTEGER NOT NULL DEFAULT 0,
                FOREIGN KEY (song_id) REFERENCES songs(id) ON DELETE CASCADE
            );

            CREATE TABLE IF NOT EXISTS watched_folders (
                path TEXT PRIMARY KEY,
                path_key TEXT NOT NULL UNIQUE,
                added_at_ms INTEGER NOT NULL,
                enabled INTEGER NOT NULL DEFAULT 1
            );

            CREATE TABLE IF NOT EXISTS app_settings (
                key TEXT PRIMARY KEY,
                value_json TEXT NOT NULL
            );

            CREATE TABLE IF NOT EXISTS playback_session (
                id INTEGER PRIMARY KEY CHECK (id = 1),
                queue_json TEXT NOT NULL,
                current_index INTEGER NOT NULL DEFAULT -1,
                position_ms INTEGER NOT NULL DEFAULT 0,
                shuffle INTEGER NOT NULL DEFAULT 0,
                repeat_mode TEXT NOT NULL DEFAULT 'off'
            );
            ",
        )?;
        Ok(Self { conn })
    }

    pub fn get_existing_file_signatures(&self) -> Result<HashMap<String, (i64, i64, String)>, BackendError> {
        let mut stmt = self
            .conn
            .prepare("SELECT file_path_key, file_size, modified_ms, id FROM songs")?;
        let rows = stmt.query_map([], |row| {
            Ok((
                row.get::<_, String>(0)?,
                (
                    row.get::<_, i64>(1)?,
                    row.get::<_, i64>(2)?,
                    row.get::<_, String>(3)?,
                ),
            ))
        })?;
        let mut map = HashMap::new();
        for row in rows {
            let (k, v) = row?;
            map.insert(k, v);
        }
        Ok(map)
    }

    pub fn upsert_track(&mut self, t: &ExtractedTrack) -> Result<(), BackendError> {
        let key = normalize_path_key(&t.file_path);
        let tx = self.conn.transaction()?;
        let existing_date: Option<i64> = tx
            .query_row(
                "SELECT date_added_ms FROM songs WHERE id = ?1",
                params![t.id],
                |r| r.get(0),
            )
            .optional()?;
        let date_added = existing_date.unwrap_or(t.date_added_ms);

        // Preserve user-saved lyrics if newly extracted track has none
        let existing_lyrics: Option<(Option<String>, i64)> = tx
            .query_row(
                "SELECT lyrics_text, is_synced_lyrics FROM songs WHERE id = ?1",
                params![t.id],
                |r| Ok((r.get(0)?, r.get(1)?)),
            )
            .optional()?;
        let (lyrics_text, is_synced) = match (&t.lyrics_text, existing_lyrics) {
            (Some(new_text), _) if !new_text.trim().is_empty() => {
                (Some(new_text.clone()), if t.is_synced_lyrics { 1 } else { 0 })
            }
            (_, Some((Some(old_text), old_synced))) if !old_text.trim().is_empty() => {
                (Some(old_text), old_synced)
            }
            _ => (None, 0),
        };

        tx.execute(
            "INSERT INTO songs (
                id, title, artist, album_artist, album, genre,
                track_number, disc_number, year, duration_ms,
                file_path, file_path_key, parent_dir, file_size, modified_ms, date_added_ms,
                codec, bitrate_kbps, sample_rate_hz, bit_depth, channels,
                artwork_path, replaygain_track_db, replaygain_track_peak,
                replaygain_album_db, replaygain_album_peak, lyrics_text, is_synced_lyrics
            ) VALUES (
                ?1, ?2, ?3, ?4, ?5, ?6,
                ?7, ?8, ?9, ?10,
                ?11, ?12, ?13, ?14, ?15, ?16,
                ?17, ?18, ?19, ?20, ?21,
                ?22, ?23, ?24,
                ?25, ?26, ?27, ?28
            )
            ON CONFLICT(id) DO UPDATE SET
                title = excluded.title,
                artist = excluded.artist,
                album_artist = excluded.album_artist,
                album = excluded.album,
                genre = excluded.genre,
                track_number = excluded.track_number,
                disc_number = excluded.disc_number,
                year = excluded.year,
                duration_ms = excluded.duration_ms,
                file_path = excluded.file_path,
                file_path_key = excluded.file_path_key,
                parent_dir = excluded.parent_dir,
                file_size = excluded.file_size,
                modified_ms = excluded.modified_ms,
                codec = excluded.codec,
                bitrate_kbps = excluded.bitrate_kbps,
                sample_rate_hz = excluded.sample_rate_hz,
                bit_depth = excluded.bit_depth,
                channels = excluded.channels,
                artwork_path = excluded.artwork_path,
                replaygain_track_db = excluded.replaygain_track_db,
                replaygain_track_peak = excluded.replaygain_track_peak,
                replaygain_album_db = excluded.replaygain_album_db,
                replaygain_album_peak = excluded.replaygain_album_peak,
                lyrics_text = excluded.lyrics_text,
                is_synced_lyrics = excluded.is_synced_lyrics",
            params![
                t.id,
                t.title,
                t.artist,
                t.album_artist,
                t.album,
                t.genre,
                t.track_number,
                t.disc_number,
                t.year,
                t.duration_ms,
                t.file_path,
                key,
                t.parent_dir,
                t.file_size,
                t.modified_ms,
                date_added,
                t.codec,
                t.bitrate_kbps,
                t.sample_rate_hz,
                t.bit_depth,
                t.channels,
                t.artwork_path,
                t.replaygain_track_db,
                t.replaygain_track_peak,
                t.replaygain_album_db,
                t.replaygain_album_peak,
                lyrics_text,
                is_synced,
            ],
        )?;

        tx.execute("DELETE FROM songs_fts WHERE song_id = ?1", params![t.id])?;
        tx.execute(
            "INSERT INTO songs_fts (song_id, title, artist, album, genre) VALUES (?1, ?2, ?3, ?4, ?5)",
            params![t.id, t.title, t.artist, t.album, t.genre],
        )?;

        tx.commit()?;
        Ok(())
    }

    pub fn remove_songs_by_ids(&mut self, ids: &[String]) -> Result<u64, BackendError> {
        if ids.is_empty() {
            return Ok(0);
        }
        let tx = self.conn.transaction()?;
        let mut removed = 0u64;
        for id in ids {
            tx.execute("DELETE FROM songs_fts WHERE song_id = ?1", params![id])?;
            removed += tx.execute("DELETE FROM songs WHERE id = ?1", params![id])? as u64;
        }
        tx.commit()?;
        Ok(removed)
    }

    pub fn prune_missing_in_roots(&mut self, active_keys: &HashSet<String>, roots: &[String]) -> Result<u64, BackendError> {
        let root_keys: Vec<String> = roots
            .iter()
            .map(|r| {
                let mut k = normalize_path_key(r);
                if !k.ends_with('/') {
                    k.push('/');
                }
                k
            })
            .collect();

        let to_remove: Vec<String> = {
            let mut stmt = self
                .conn
                .prepare("SELECT id, file_path_key FROM songs")?;
            let rows = stmt.query_map([], |r| Ok((r.get::<_, String>(0)?, r.get::<_, String>(1)?)))?;
            let mut out = Vec::new();
            for row in rows {
                let (id, key) = row?;
                let inside_enabled_root = root_keys.iter().any(|rk| key.starts_with(rk));
                if !inside_enabled_root || !active_keys.contains(&key) {
                    if !Path::new(&key).exists() || !inside_enabled_root {
                        out.push(id);
                    }
                }
            }
            out
        };

        self.remove_songs_by_ids(&to_remove)
    }

    pub fn add_folder(&self, path: &str) -> Result<WatchedFolder, BackendError> {
        let trimmed = path.trim().to_string();
        if trimmed.is_empty() {
            return Err(BackendError::InvalidArgument("Folder path cannot be empty".into()));
        }
        let key = normalize_path_key(&trimmed);
        let ts = now_ms();
        self.conn.execute(
            "INSERT INTO watched_folders (path, path_key, added_at_ms, enabled)
             VALUES (?1, ?2, ?3, 1)
             ON CONFLICT(path_key) DO UPDATE SET path = excluded.path, enabled = 1",
            params![trimmed, key, ts],
        )?;
        Ok(WatchedFolder {
            exists: Path::new(&trimmed).is_dir(),
            path: trimmed,
            added_at_ms: ts,
            enabled: true,
            song_count: 0,
        })
    }

    pub fn remove_folder(&mut self, path: &str) -> Result<u64, BackendError> {
        let key = normalize_path_key(path);
        let prefix = if key.ends_with('/') { key.clone() } else { format!("{key}/") };
        self.conn.execute(
            "DELETE FROM watched_folders WHERE path_key = ?1",
            params![key],
        )?;
        let ids: Vec<String> = {
            let mut stmt = self
                .conn
                .prepare("SELECT id, file_path_key FROM songs")?;
            let rows = stmt.query_map([], |r| Ok((r.get::<_, String>(0)?, r.get::<_, String>(1)?)))?;
            let mut out = Vec::new();
            for row in rows {
                let (id, fk) = row?;
                if fk.starts_with(&prefix) {
                    out.push(id);
                }
            }
            out
        };
        self.remove_songs_by_ids(&ids)
    }

    pub fn get_watched_folders(&self) -> Result<Vec<WatchedFolder>, BackendError> {
        let mut stmt = self.conn.prepare(
            "SELECT path, added_at_ms, enabled FROM watched_folders ORDER BY added_at_ms ASC",
        )?;
        let rows: Vec<(String, i64, bool)> = stmt
            .query_map([], |r| Ok((r.get(0)?, r.get(1)?, r.get::<_, i64>(2)? != 0)))?
            .collect::<Result<_, _>>()?;

        let mut song_stmt = self.conn.prepare("SELECT file_path_key FROM songs")?;
        let song_keys: Vec<String> = song_stmt
            .query_map([], |r| r.get(0))?
            .collect::<Result<_, _>>()?;

        let out = rows
            .into_iter()
            .map(|(path, added_at_ms, enabled)| {
                let mut prefix = normalize_path_key(&path);
                if !prefix.ends_with('/') {
                    prefix.push('/');
                }
                let song_count = song_keys.iter().filter(|k| k.starts_with(&prefix)).count() as i64;
                WatchedFolder {
                    exists: Path::new(&path).is_dir(),
                    path,
                    added_at_ms,
                    enabled,
                    song_count,
                }
            })
            .collect();
        Ok(out)
    }

    fn song_select_sql() -> &'static str {
        "SELECT
            s.id, s.title, s.artist, s.album_artist, s.album, s.genre,
            s.track_number, s.disc_number, s.year, s.duration_ms,
            s.file_path, s.parent_dir, s.file_size, s.modified_ms, s.date_added_ms,
            s.codec, s.bitrate_kbps, s.sample_rate_hz, s.bit_depth, s.channels,
            s.artwork_path, s.replaygain_track_db, s.replaygain_track_peak,
            s.replaygain_album_db, s.replaygain_album_peak,
            CASE WHEN s.lyrics_text IS NOT NULL AND LENGTH(TRIM(s.lyrics_text)) > 0 THEN 1 ELSE 0 END,
            CASE WHEN f.song_id IS NOT NULL THEN 1 ELSE 0 END,
            COALESCE(e.play_count, 0),
            COALESCE(e.last_played_ms, 0)
        FROM songs s
        LEFT JOIN favorites f ON f.song_id = s.id
        LEFT JOIN song_engagements e ON e.song_id = s.id"
    }

    fn map_song(row: &rusqlite::Row<'_>) -> rusqlite::Result<Song> {
        Ok(Song {
            id: row.get(0)?,
            title: row.get(1)?,
            artist: row.get(2)?,
            album_artist: row.get(3)?,
            album: row.get(4)?,
            genre: row.get(5)?,
            track_number: row.get(6)?,
            disc_number: row.get(7)?,
            year: row.get(8)?,
            duration_ms: row.get(9)?,
            file_path: row.get(10)?,
            parent_dir: row.get(11)?,
            file_size: row.get(12)?,
            modified_ms: row.get(13)?,
            date_added_ms: row.get(14)?,
            codec: row.get(15)?,
            bitrate_kbps: row.get(16)?,
            sample_rate_hz: row.get(17)?,
            bit_depth: row.get(18)?,
            channels: row.get(19)?,
            artwork_path: row.get(20)?,
            replaygain_track_db: row.get(21)?,
            replaygain_track_peak: row.get(22)?,
            replaygain_album_db: row.get(23)?,
            replaygain_album_peak: row.get(24)?,
            has_lyrics: row.get::<_, i64>(25)? != 0,
            is_favorite: row.get::<_, i64>(26)? != 0,
            play_count: row.get(27)?,
            last_played_ms: row.get(28)?,
        })
    }

    pub fn get_songs(&self, sort: &str, limit: Option<i64>) -> Result<Vec<Song>, BackendError> {
        let order = match sort {
            "artist" => "ORDER BY LOWER(s.artist) ASC, LOWER(s.album) ASC, COALESCE(s.disc_number, 1) ASC, COALESCE(s.track_number, 9999) ASC, LOWER(s.title) ASC",
            "album" => "ORDER BY LOWER(s.album) ASC, COALESCE(s.disc_number, 1) ASC, COALESCE(s.track_number, 9999) ASC, LOWER(s.title) ASC",
            "date_added" => "ORDER BY s.date_added_ms DESC, LOWER(s.title) ASC",
            "date_added_asc" => "ORDER BY s.date_added_ms ASC, LOWER(s.title) ASC",
            "duration" => "ORDER BY s.duration_ms DESC, LOWER(s.title) ASC",
            "most_played" => "ORDER BY COALESCE(e.play_count, 0) DESC, COALESCE(e.last_played_ms, 0) DESC, LOWER(s.title) ASC",
            "recently_played" => "ORDER BY COALESCE(e.last_played_ms, 0) DESC, LOWER(s.title) ASC",
            "year" => "ORDER BY COALESCE(s.year, 0) DESC, LOWER(s.title) ASC",
            _ => "ORDER BY LOWER(s.title) ASC, LOWER(s.artist) ASC",
        };
        let lim = limit.map(|l| format!(" LIMIT {}", l.max(1))).unwrap_or_default();
        let sql = format!("{} {} {}", Self::song_select_sql(), order, lim);
        let mut stmt = self.conn.prepare(&sql)?;
        let songs = stmt.query_map([], Self::map_song)?.collect::<Result<_, _>>()?;
        Ok(songs)
    }

    pub fn get_favorites(&self) -> Result<Vec<Song>, BackendError> {
        let sql = format!(
            "{} WHERE f.song_id IS NOT NULL ORDER BY f.added_at_ms DESC",
            Self::song_select_sql()
        );
        let mut stmt = self.conn.prepare(&sql)?;
        let songs = stmt.query_map([], Self::map_song)?.collect::<Result<_, _>>()?;
        Ok(songs)
    }

    pub fn get_albums(&self, sort: &str) -> Result<Vec<AlbumSummary>, BackendError> {
        let order = match sort {
            "artist" => "ORDER BY LOWER(s.album_artist) ASC, LOWER(s.album) ASC",
            "year" => "ORDER BY MAX(COALESCE(s.year, 0)) DESC, LOWER(s.album) ASC",
            "date_added" => "ORDER BY MAX(s.date_added_ms) DESC, LOWER(s.album) ASC",
            "song_count" => "ORDER BY COUNT(*) DESC, LOWER(s.album) ASC",
            "most_played" => "ORDER BY SUM(COALESCE(e.play_count, 0)) DESC, MAX(s.date_added_ms) DESC, LOWER(s.album) ASC",
            "recently_played" => "ORDER BY MAX(COALESCE(e.last_played_ms, 0)) DESC, MAX(s.date_added_ms) DESC",
            _ => "ORDER BY LOWER(s.album) ASC, LOWER(s.album_artist) ASC",
        };
        let sql = format!(
            "SELECT
                s.album,
                s.album_artist,
                MAX(s.year),
                COUNT(*),
                SUM(s.duration_ms),
                MAX(s.artwork_path),
                MAX(s.date_added_ms),
                SUM(COALESCE(e.play_count, 0))
            FROM songs s
            LEFT JOIN song_engagements e ON e.song_id = s.id
            GROUP BY s.album, s.album_artist
            {}",
            order
        );
        let mut stmt = self.conn.prepare(&sql)?;
        let out = stmt
            .query_map([], |r| {
                Ok(AlbumSummary {
                    name: r.get(0)?,
                    artist: r.get(1)?,
                    year: r.get(2)?,
                    song_count: r.get(3)?,
                    total_duration_ms: r.get(4)?,
                    artwork_path: r.get(5)?,
                    date_added_ms: r.get(6)?,
                    play_count: r.get(7)?,
                })
            })?
            .collect::<Result<_, _>>()?;
        Ok(out)
    }

    pub fn get_album_songs(&self, album: &str, artist: &str) -> Result<Vec<Song>, BackendError> {
        let sql = format!(
            "{} WHERE s.album = ?1 AND (?2 = '' OR s.album_artist = ?2)
             ORDER BY COALESCE(s.disc_number, 1) ASC, COALESCE(s.track_number, 9999) ASC, LOWER(s.title) ASC",
            Self::song_select_sql()
        );
        let mut stmt = self.conn.prepare(&sql)?;
        let out = stmt
            .query_map(params![album, artist], Self::map_song)?
            .collect::<Result<_, _>>()?;
        Ok(out)
    }

    pub fn get_artists(&self, sort: &str) -> Result<Vec<ArtistSummary>, BackendError> {
        let order = match sort {
            "song_count" => "ORDER BY COUNT(*) DESC, LOWER(s.album_artist) ASC",
            "most_played" => "ORDER BY SUM(COALESCE(e.play_count, 0)) DESC, COUNT(*) DESC, LOWER(s.album_artist) ASC",
            "recently_played" => "ORDER BY MAX(COALESCE(e.last_played_ms, 0)) DESC, LOWER(s.album_artist) ASC",
            _ => "ORDER BY LOWER(s.album_artist) ASC",
        };
        let sql = format!(
            "SELECT
                s.album_artist,
                COUNT(*),
                COUNT(DISTINCT s.album),
                SUM(s.duration_ms),
                MAX(s.artwork_path),
                SUM(COALESCE(e.play_count, 0))
            FROM songs s
            LEFT JOIN song_engagements e ON e.song_id = s.id
            GROUP BY s.album_artist
            {}",
            order
        );
        let mut stmt = self.conn.prepare(&sql)?;
        let out = stmt
            .query_map([], |r| {
                Ok(ArtistSummary {
                    name: r.get(0)?,
                    song_count: r.get(1)?,
                    album_count: r.get(2)?,
                    total_duration_ms: r.get(3)?,
                    artwork_path: r.get(4)?,
                    play_count: r.get(5)?,
                })
            })?
            .collect::<Result<_, _>>()?;
        Ok(out)
    }

    pub fn get_artist_detail(&self, name: &str) -> Result<ArtistDetail, BackendError> {
        let songs_sql = format!(
            "{} WHERE s.album_artist = ?1 OR s.artist = ?1
             ORDER BY COALESCE(s.year, 0) DESC, LOWER(s.album) ASC, COALESCE(s.disc_number, 1) ASC, COALESCE(s.track_number, 9999) ASC, LOWER(s.title) ASC",
            Self::song_select_sql()
        );
        let mut stmt = self.conn.prepare(&songs_sql)?;
        let songs: Vec<Song> = stmt
            .query_map(params![name], Self::map_song)?
            .collect::<Result<_, _>>()?;

        let mut album_stmt = self.conn.prepare(
            "SELECT
                s.album, s.album_artist, MAX(s.year), COUNT(*), SUM(s.duration_ms),
                MAX(s.artwork_path), MAX(s.date_added_ms), SUM(COALESCE(e.play_count, 0))
            FROM songs s
            LEFT JOIN song_engagements e ON e.song_id = s.id
            WHERE s.album_artist = ?1 OR s.artist = ?1
            GROUP BY s.album, s.album_artist
            ORDER BY MAX(COALESCE(s.year, 0)) DESC, LOWER(s.album) ASC",
        )?;
        let albums: Vec<AlbumSummary> = album_stmt
            .query_map(params![name], |r| {
                Ok(AlbumSummary {
                    name: r.get(0)?,
                    artist: r.get(1)?,
                    year: r.get(2)?,
                    song_count: r.get(3)?,
                    total_duration_ms: r.get(4)?,
                    artwork_path: r.get(5)?,
                    date_added_ms: r.get(6)?,
                    play_count: r.get(7)?,
                })
            })?
            .collect::<Result<_, _>>()?;

        let artist = ArtistSummary {
            name: name.to_string(),
            song_count: songs.len() as i64,
            album_count: albums.len() as i64,
            total_duration_ms: songs.iter().map(|s| s.duration_ms).sum(),
            artwork_path: songs.iter().find_map(|s| s.artwork_path.clone()),
            play_count: songs.iter().map(|s| s.play_count).sum(),
        };

        Ok(ArtistDetail {
            artist,
            albums,
            songs,
        })
    }

    pub fn get_genres(&self) -> Result<Vec<GenreSummary>, BackendError> {
        let mut stmt = self.conn.prepare(
            "SELECT genre, COUNT(*), MAX(artwork_path)
             FROM songs
             WHERE LENGTH(TRIM(genre)) > 0
             GROUP BY genre
             ORDER BY COUNT(*) DESC, LOWER(genre) ASC",
        )?;
        let out = stmt
            .query_map([], |r| {
                Ok(GenreSummary {
                    name: r.get(0)?,
                    song_count: r.get(1)?,
                    artwork_path: r.get(2)?,
                })
            })?
            .collect::<Result<_, _>>()?;
        Ok(out)
    }

    pub fn get_genre_songs(&self, genre: &str) -> Result<Vec<Song>, BackendError> {
        let sql = format!(
            "{} WHERE s.genre = ?1 ORDER BY LOWER(s.artist) ASC, LOWER(s.title) ASC",
            Self::song_select_sql()
        );
        let mut stmt = self.conn.prepare(&sql)?;
        let out = stmt
            .query_map(params![genre], Self::map_song)?
            .collect::<Result<_, _>>()?;
        Ok(out)
    }

    pub fn get_folders(&self) -> Result<Vec<FolderSummary>, BackendError> {
        let watched_keys: HashSet<String> = self
            .get_watched_folders()?
            .into_iter()
            .map(|f| normalize_path_key(&f.path))
            .collect();
        let mut stmt = self.conn.prepare(
            "SELECT parent_dir, COUNT(*), MAX(artwork_path)
             FROM songs
             GROUP BY parent_dir
             ORDER BY LOWER(parent_dir) ASC",
        )?;
        let out = stmt
            .query_map([], |r| {
                let path: String = r.get(0)?;
                let name = Path::new(&path)
                    .file_name()
                    .and_then(|n| n.to_str())
                    .filter(|s| !s.is_empty())
                    .unwrap_or(&path)
                    .to_string();
                let is_watched_root = watched_keys.contains(&normalize_path_key(&path));
                Ok(FolderSummary {
                    path,
                    name,
                    song_count: r.get(1)?,
                    artwork_path: r.get(2)?,
                    is_watched_root,
                })
            })?
            .collect::<Result<_, _>>()?;
        Ok(out)
    }

    pub fn get_folder_songs(&self, parent_dir: &str) -> Result<Vec<Song>, BackendError> {
        let sql = format!(
            "{} WHERE s.parent_dir = ?1 ORDER BY COALESCE(s.disc_number, 1) ASC, COALESCE(s.track_number, 9999) ASC, LOWER(s.title) ASC",
            Self::song_select_sql()
        );
        let mut stmt = self.conn.prepare(&sql)?;
        let out = stmt
            .query_map(params![parent_dir], Self::map_song)?
            .collect::<Result<_, _>>()?;
        Ok(out)
    }

    pub fn get_library_summary(&self) -> Result<LibrarySummary, BackendError> {
        let (song_count, total_duration_ms): (i64, i64) = self.conn.query_row(
            "SELECT COUNT(*), COALESCE(SUM(duration_ms), 0) FROM songs",
            [],
            |r| Ok((r.get(0)?, r.get(1)?)),
        )?;
        let album_count: i64 = self.conn.query_row(
            "SELECT COUNT(*) FROM (SELECT 1 FROM songs GROUP BY album, album_artist)",
            [],
            |r| r.get(0),
        )?;
        let artist_count: i64 = self.conn.query_row(
            "SELECT COUNT(DISTINCT album_artist) FROM songs",
            [],
            |r| r.get(0),
        )?;
        let playlist_count: i64 =
            self.conn
                .query_row("SELECT COUNT(*) FROM playlists", [], |r| r.get(0))?;
        let favorite_count: i64 =
            self.conn
                .query_row("SELECT COUNT(*) FROM favorites", [], |r| r.get(0))?;
        let watched_folder_count: i64 = self.conn.query_row(
            "SELECT COUNT(*) FROM watched_folders WHERE enabled = 1",
            [],
            |r| r.get(0),
        )?;
        Ok(LibrarySummary {
            song_count,
            album_count,
            artist_count,
            playlist_count,
            favorite_count,
            watched_folder_count,
            total_duration_ms,
        })
    }

    pub fn toggle_favorite(&self, song_id: &str) -> Result<bool, BackendError> {
        let exists: Option<i64> = self
            .conn
            .query_row(
                "SELECT 1 FROM favorites WHERE song_id = ?1",
                params![song_id],
                |r| r.get(0),
            )
            .optional()?;
        if exists.is_some() {
            self.conn
                .execute("DELETE FROM favorites WHERE song_id = ?1", params![song_id])?;
            Ok(false)
        } else {
            self.conn.execute(
                "INSERT OR IGNORE INTO favorites (song_id, added_at_ms) VALUES (?1, ?2)",
                params![song_id, now_ms()],
            )?;
            Ok(true)
        }
    }

    pub fn record_play(&self, song_id: &str, duration_ms: i64) -> Result<(), BackendError> {
        let exists: Option<i64> = self
            .conn
            .query_row("SELECT 1 FROM songs WHERE id = ?1", params![song_id], |r| r.get(0))
            .optional()?;
        if exists.is_none() {
            return Ok(());
        }
        let ts = now_ms();
        self.conn.execute(
            "INSERT INTO song_engagements (song_id, play_count, total_play_duration_ms, last_played_ms)
             VALUES (?1, 1, ?2, ?3)
             ON CONFLICT(song_id) DO UPDATE SET
                 play_count = play_count + 1,
                 total_play_duration_ms = total_play_duration_ms + excluded.total_play_duration_ms,
                 last_played_ms = excluded.last_played_ms",
            params![song_id, duration_ms.max(0), ts],
        )?;
        Ok(())
    }

    pub fn get_stats(&self) -> Result<ListeningStats, BackendError> {
        let (total_plays, total_listen_ms, unique_songs_played): (i64, i64, i64) =
            self.conn.query_row(
                "SELECT COALESCE(SUM(play_count), 0), COALESCE(SUM(total_play_duration_ms), 0), COUNT(*) FROM song_engagements WHERE play_count > 0",
                [],
                |r| Ok((r.get(0)?, r.get(1)?, r.get(2)?)),
            )?;
        let library = self.get_library_summary()?;
        let top_songs = self.get_songs("most_played", Some(15))?
            .into_iter()
            .filter(|s| s.play_count > 0)
            .collect();
        let recently_played = self.get_songs("recently_played", Some(20))?
            .into_iter()
            .filter(|s| s.last_played_ms > 0)
            .collect();
        let top_albums = self.get_albums("most_played")?
            .into_iter()
            .take(12)
            .collect();
        let top_artists = self.get_artists("most_played")?
            .into_iter()
            .take(12)
            .collect();
        Ok(ListeningStats {
            total_plays,
            total_listen_ms,
            unique_songs_played,
            library,
            top_songs,
            top_albums,
            top_artists,
            recently_played,
        })
    }

    pub fn get_mixes(&self) -> Result<MixesSnapshot, BackendError> {
        let all = self.get_songs("date_added", None)?;
        if all.is_empty() {
            return Ok(MixesSnapshot {
                time_of_day_songs: Vec::new(),
                rediscover_songs: Vec::new(),
                your_mix_songs: Vec::new(),
            });
        }
        let mut by_recent_play = all.clone();
        by_recent_play.sort_by(|a, b| b.last_played_ms.cmp(&a.last_played_ms).then(b.play_count.cmp(&a.play_count)));
        let time_of_day_songs: Vec<Song> = by_recent_play.iter().take(20).cloned().collect();

        // Rediscover: older/unplayed or least recently played
        let mut rediscover = all.clone();
        rediscover.sort_by(|a, b| a.last_played_ms.cmp(&b.last_played_ms).then(a.play_count.cmp(&b.play_count)));
        let rediscover_songs: Vec<Song> = rediscover.into_iter().take(20).collect();

        // Your Mix: favorites first, then most played, then recently added
        let mut your_mix = all;
        your_mix.sort_by(|a, b| {
            b.is_favorite
                .cmp(&a.is_favorite)
                .then(b.play_count.cmp(&a.play_count))
                .then(b.date_added_ms.cmp(&a.date_added_ms))
        });
        let your_mix_songs: Vec<Song> = your_mix.into_iter().take(25).collect();

        Ok(MixesSnapshot {
            time_of_day_songs,
            rediscover_songs,
            your_mix_songs,
        })
    }

    pub fn get_playlists(&self) -> Result<Vec<PlaylistSummary>, BackendError> {
        let mut stmt = self.conn.prepare(
            "SELECT id, name, created_at_ms, last_modified_ms, cover_color_argb
             FROM playlists ORDER BY last_modified_ms DESC",
        )?;
        let rows: Vec<(String, String, i64, i64, Option<i64>)> = stmt
            .query_map([], |r| Ok((r.get(0)?, r.get(1)?, r.get(2)?, r.get(3)?, r.get(4)?)))?
            .collect::<Result<_, _>>()?;

        let mut playlists = Vec::with_capacity(rows.len());
        for (id, name, created_at_ms, last_modified_ms, cover_color_argb) in rows {
            let mut s_stmt = self.conn.prepare(
                "SELECT s.id, s.duration_ms, s.artwork_path
                 FROM playlist_songs ps
                 INNER JOIN songs s ON s.id = ps.song_id
                 WHERE ps.playlist_id = ?1
                 ORDER BY ps.position ASC",
            )?;
            let mut song_ids = Vec::new();
            let mut total_duration_ms = 0i64;
            let mut cover_art_paths = Vec::new();
            let s_rows = s_stmt.query_map(params![id], |r| {
                Ok((
                    r.get::<_, String>(0)?,
                    r.get::<_, i64>(1)?,
                    r.get::<_, Option<String>>(2)?,
                ))
            })?;
            for sr in s_rows {
                let (sid, dur, art) = sr?;
                song_ids.push(sid);
                total_duration_ms += dur;
                if let Some(a) = art {
                    if cover_art_paths.len() < 4 && !cover_art_paths.contains(&a) {
                        cover_art_paths.push(a);
                    }
                }
            }
            let song_count = song_ids.len() as i64;
            playlists.push(PlaylistSummary {
                id,
                name,
                created_at_ms,
                last_modified_ms,
                cover_color_argb,
                song_count,
                total_duration_ms,
                cover_art_paths,
                song_ids,
            });
        }
        Ok(playlists)
    }

    pub fn get_playlist_songs(&self, playlist_id: &str) -> Result<Vec<Song>, BackendError> {
        let sql = format!(
            "{} INNER JOIN playlist_songs ps ON ps.song_id = s.id
             WHERE ps.playlist_id = ?1
             ORDER BY ps.position ASC",
            Self::song_select_sql()
        );
        let mut stmt = self.conn.prepare(&sql)?;
        let out = stmt
            .query_map(params![playlist_id], Self::map_song)?
            .collect::<Result<_, _>>()?;
        Ok(out)
    }

    pub fn create_playlist(
        &self,
        name: &str,
        song_ids: &[String],
        cover_color_argb: Option<i64>,
    ) -> Result<PlaylistSummary, BackendError> {
        let trimmed = name.trim();
        if trimmed.is_empty() {
            return Err(BackendError::InvalidArgument("Playlist name cannot be empty".into()));
        }
        let ts = now_ms();
        let id = format!("pl_{ts}_{}", song_ids.len());
        self.conn.execute(
            "INSERT INTO playlists (id, name, created_at_ms, last_modified_ms, cover_color_argb)
             VALUES (?1, ?2, ?3, ?3, ?4)",
            params![id, trimmed, ts, cover_color_argb],
        )?;
        self.add_songs_to_playlist(&id, song_ids)?;
        self.get_playlists()?
            .into_iter()
            .find(|p| p.id == id)
            .ok_or_else(|| BackendError::NotFound(id))
    }

    pub fn rename_playlist(&self, id: &str, name: &str) -> Result<(), BackendError> {
        let trimmed = name.trim();
        if trimmed.is_empty() {
            return Err(BackendError::InvalidArgument("Playlist name cannot be empty".into()));
        }
        self.conn.execute(
            "UPDATE playlists SET name = ?2, last_modified_ms = ?3 WHERE id = ?1",
            params![id, trimmed, now_ms()],
        )?;
        Ok(())
    }

    pub fn delete_playlist(&self, id: &str) -> Result<(), BackendError> {
        self.conn
            .execute("DELETE FROM playlists WHERE id = ?1", params![id])?;
        Ok(())
    }

    pub fn add_songs_to_playlist(&self, playlist_id: &str, song_ids: &[String]) -> Result<(), BackendError> {
        if song_ids.is_empty() {
            return Ok(());
        }
        let mut next_pos: i64 = self.conn.query_row(
            "SELECT COALESCE(MAX(position), -1) + 1 FROM playlist_songs WHERE playlist_id = ?1",
            params![playlist_id],
            |r| r.get(0),
        )?;
        for sid in song_ids {
            let changed = self.conn.execute(
                "INSERT OR IGNORE INTO playlist_songs (playlist_id, song_id, position) VALUES (?1, ?2, ?3)",
                params![playlist_id, sid, next_pos],
            )?;
            if changed > 0 {
                next_pos += 1;
            }
        }
        self.conn.execute(
            "UPDATE playlists SET last_modified_ms = ?2 WHERE id = ?1",
            params![playlist_id, now_ms()],
        )?;
        Ok(())
    }

    pub fn remove_song_from_playlist(&self, playlist_id: &str, song_id: &str) -> Result<(), BackendError> {
        self.conn.execute(
            "DELETE FROM playlist_songs WHERE playlist_id = ?1 AND song_id = ?2",
            params![playlist_id, song_id],
        )?;
        self.conn.execute(
            "UPDATE playlists SET last_modified_ms = ?2 WHERE id = ?1",
            params![playlist_id, now_ms()],
        )?;
        Ok(())
    }

    pub fn reorder_playlist(&mut self, playlist_id: &str, ordered_song_ids: &[String]) -> Result<(), BackendError> {
        let tx = self.conn.transaction()?;
        tx.execute(
            "DELETE FROM playlist_songs WHERE playlist_id = ?1",
            params![playlist_id],
        )?;
        for (idx, sid) in ordered_song_ids.iter().enumerate() {
            tx.execute(
                "INSERT OR IGNORE INTO playlist_songs (playlist_id, song_id, position) VALUES (?1, ?2, ?3)",
                params![playlist_id, sid, idx as i64],
            )?;
        }
        tx.execute(
            "UPDATE playlists SET last_modified_ms = ?2 WHERE id = ?1",
            params![playlist_id, now_ms()],
        )?;
        tx.commit()?;
        Ok(())
    }

    pub fn search(&self, query: &str) -> Result<SearchResults, BackendError> {
        let q = query.trim();
        if q.is_empty() {
            return Ok(SearchResults {
                query: String::new(),
                songs: Vec::new(),
                albums: Vec::new(),
                artists: Vec::new(),
                playlists: Vec::new(),
            });
        }
        let pattern = format!("%{}%", q.to_lowercase());
        // Try FTS5 prefix match first, falling back gracefully on special punctuation
        let fts_query = q
            .split_whitespace()
            .filter_map(|tok| {
                let clean: String = tok.chars().filter(|c| c.is_alphanumeric()).collect();
                if clean.is_empty() { None } else { Some(format!("\"{clean}\"*")) }
            })
            .collect::<Vec<_>>()
            .join(" ");

        let songs: Vec<Song> = if !fts_query.is_empty() {
            let sql = format!(
                "{} INNER JOIN songs_fts fts ON fts.song_id = s.id
                 WHERE songs_fts MATCH ?1
                 ORDER BY LOWER(s.title) ASC
                 LIMIT 60",
                Self::song_select_sql()
            );
            let res = self.conn.prepare(&sql).and_then(|mut st| {
                st.query_map(params![fts_query], Self::map_song)?
                    .collect::<Result<Vec<_>, _>>()
            });
            match res {
                Ok(v) if !v.is_empty() => v,
                _ => self.search_songs_like(&pattern)?,
            }
        } else {
            self.search_songs_like(&pattern)?
        };

        let mut album_stmt = self.conn.prepare(
            "SELECT
                s.album, s.album_artist, MAX(s.year), COUNT(*), SUM(s.duration_ms),
                MAX(s.artwork_path), MAX(s.date_added_ms), SUM(COALESCE(e.play_count, 0))
            FROM songs s
            LEFT JOIN song_engagements e ON e.song_id = s.id
            WHERE LOWER(s.album) LIKE ?1 OR LOWER(s.album_artist) LIKE ?1
            GROUP BY s.album, s.album_artist
            ORDER BY LOWER(s.album) ASC
            LIMIT 24",
        )?;
        let albums = album_stmt
            .query_map(params![pattern], |r| {
                Ok(AlbumSummary {
                    name: r.get(0)?,
                    artist: r.get(1)?,
                    year: r.get(2)?,
                    song_count: r.get(3)?,
                    total_duration_ms: r.get(4)?,
                    artwork_path: r.get(5)?,
                    date_added_ms: r.get(6)?,
                    play_count: r.get(7)?,
                })
            })?
            .collect::<Result<_, _>>()?;

        let mut artist_stmt = self.conn.prepare(
            "SELECT
                s.album_artist, COUNT(*), COUNT(DISTINCT s.album), SUM(s.duration_ms),
                MAX(s.artwork_path), SUM(COALESCE(e.play_count, 0))
            FROM songs s
            LEFT JOIN song_engagements e ON e.song_id = s.id
            WHERE LOWER(s.album_artist) LIKE ?1
            GROUP BY s.album_artist
            ORDER BY LOWER(s.album_artist) ASC
            LIMIT 24",
        )?;
        let artists = artist_stmt
            .query_map(params![pattern], |r| {
                Ok(ArtistSummary {
                    name: r.get(0)?,
                    song_count: r.get(1)?,
                    album_count: r.get(2)?,
                    total_duration_ms: r.get(3)?,
                    artwork_path: r.get(4)?,
                    play_count: r.get(5)?,
                })
            })?
            .collect::<Result<_, _>>()?;

        let playlists = self
            .get_playlists()?
            .into_iter()
            .filter(|p| p.name.to_lowercase().contains(&q.to_lowercase()))
            .collect();

        Ok(SearchResults {
            query: q.to_string(),
            songs,
            albums,
            artists,
            playlists,
        })
    }

    fn search_songs_like(&self, pattern: &str) -> Result<Vec<Song>, BackendError> {
        let sql = format!(
            "{} WHERE LOWER(s.title) LIKE ?1 OR LOWER(s.artist) LIKE ?1 OR LOWER(s.album) LIKE ?1 OR LOWER(s.genre) LIKE ?1
             ORDER BY LOWER(s.title) ASC LIMIT 60",
            Self::song_select_sql()
        );
        let mut stmt = self.conn.prepare(&sql)?;
        let songs = stmt
            .query_map(params![pattern], Self::map_song)?
            .collect::<Result<_, _>>()?;
        Ok(songs)
    }

    pub fn get_lyrics(&self, song_id: &str) -> Result<LyricsResult, BackendError> {
        let row: Option<(Option<String>, i64, String)> = self
            .conn
            .query_row(
                "SELECT lyrics_text, is_synced_lyrics, file_path FROM songs WHERE id = ?1",
                params![song_id],
                |r| Ok((r.get(0)?, r.get(1)?, r.get(2)?)),
            )
            .optional()?;
        let Some((db_text, is_synced, file_path)) = row else {
            return Err(BackendError::NotFound(song_id.to_string()));
        };
        if let Some(text) = db_text.filter(|s| !s.trim().is_empty()) {
            return Ok(LyricsResult {
                song_id: song_id.to_string(),
                lyrics_text: Some(text),
                is_synced: is_synced != 0,
                source: "library".to_string(),
            });
        }
        // Check sidecar .lrc / .txt live in case user added one later
        if let Some((text, synced)) = crate::metadata::load_sidecar_lyrics(Path::new(&file_path)) {
            self.save_lyrics(song_id, &text, synced)?;
            return Ok(LyricsResult {
                song_id: song_id.to_string(),
                lyrics_text: Some(text),
                is_synced: synced,
                source: "sidecar".to_string(),
            });
        }
        Ok(LyricsResult {
            song_id: song_id.to_string(),
            lyrics_text: None,
            is_synced: false,
            source: "none".to_string(),
        })
    }

    pub fn save_lyrics(&self, song_id: &str, text: &str, is_synced: bool) -> Result<(), BackendError> {
        self.conn.execute(
            "UPDATE songs SET lyrics_text = ?2, is_synced_lyrics = ?3 WHERE id = ?1",
            params![song_id, text, if is_synced { 1 } else { 0 }],
        )?;
        Ok(())
    }

    pub fn get_all_settings(&self) -> Result<serde_json::Map<String, serde_json::Value>, BackendError> {
        let mut stmt = self
            .conn
            .prepare("SELECT key, value_json FROM app_settings")?;
        let rows = stmt.query_map([], |r| Ok((r.get::<_, String>(0)?, r.get::<_, String>(1)?)))?;
        let mut map = serde_json::Map::new();
        for row in rows {
            let (k, v_str) = row?;
            if let Ok(v) = serde_json::from_str(&v_str) {
                map.insert(k, v);
            }
        }
        Ok(map)
    }

    pub fn set_setting(&self, key: &str, value: &serde_json::Value) -> Result<(), BackendError> {
        let v_str = serde_json::to_string(value)?;
        self.conn.execute(
            "INSERT INTO app_settings (key, value_json) VALUES (?1, ?2)
             ON CONFLICT(key) DO UPDATE SET value_json = excluded.value_json",
            params![key, v_str],
        )?;
        Ok(())
    }

    pub fn save_playback_session(&self, session: &PlaybackSession) -> Result<(), BackendError> {
        let queue_json = serde_json::to_string(&session.queue_song_ids)?;
        self.conn.execute(
            "INSERT INTO playback_session (id, queue_json, current_index, position_ms, shuffle, repeat_mode)
             VALUES (1, ?1, ?2, ?3, ?4, ?5)
             ON CONFLICT(id) DO UPDATE SET
                 queue_json = excluded.queue_json,
                 current_index = excluded.current_index,
                 position_ms = excluded.position_ms,
                 shuffle = excluded.shuffle,
                 repeat_mode = excluded.repeat_mode",
            params![
                queue_json,
                session.current_index,
                session.position_ms.max(0),
                if session.shuffle { 1 } else { 0 },
                session.repeat_mode,
            ],
        )?;
        Ok(())
    }

    pub fn load_playback_session(&self) -> Result<Option<PlaybackSession>, BackendError> {
        let row: Option<(String, i64, i64, i64, String)> = self
            .conn
            .query_row(
                "SELECT queue_json, current_index, position_ms, shuffle, repeat_mode FROM playback_session WHERE id = 1",
                [],
                |r| Ok((r.get(0)?, r.get(1)?, r.get(2)?, r.get(3)?, r.get(4)?)),
            )
            .optional()?;
        let Some((queue_json, current_index, position_ms, shuffle, repeat_mode)) = row else {
            return Ok(None);
        };
        let queue_song_ids: Vec<String> = serde_json::from_str(&queue_json).unwrap_or_default();
        Ok(Some(PlaybackSession {
            queue_song_ids,
            current_index,
            position_ms,
            shuffle: shuffle != 0,
            repeat_mode,
        }))
    }
}
