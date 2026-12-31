#![forbid(unsafe_code)]

use crate::db::Database;
use crate::models::{
    BackendConfig, BackendError, BackendEvent, PlaybackSession, ScanProgress,
};
use crate::scanner::run_scan_sync;
use crate::watcher::FolderWatcher;
use serde_json::{json, Value};
use std::path::{Path, PathBuf};
use std::sync::atomic::{AtomicBool, Ordering};
use std::sync::{Arc, Mutex};

pub struct BackendState {
    db: Arc<Mutex<Database>>,
    artwork_cache_dir: PathBuf,
    progress: Arc<Mutex<ScanProgress>>,
    events: Arc<Mutex<Vec<BackendEvent>>>,
    scan_cancel: Arc<AtomicBool>,
    scan_running: Arc<AtomicBool>,
    watcher: Mutex<Option<FolderWatcher>>,
}

impl BackendState {
    pub fn init(config: BackendConfig) -> Result<Arc<Self>, BackendError> {
        let data_dir = PathBuf::from(&config.data_dir);
        std::fs::create_dir_all(&data_dir)?;
        let artwork_cache_dir = config
            .artwork_cache_dir
            .map(PathBuf::from)
            .unwrap_or_else(|| data_dir.join("artwork_cache"));
        std::fs::create_dir_all(&artwork_cache_dir)?;

        let db_path = data_dir.join("cadence_library.sqlite");
        let db = Arc::new(Mutex::new(Database::open(&db_path)?));
        let progress = Arc::new(Mutex::new(ScanProgress::default()));
        let events = Arc::new(Mutex::new(Vec::new()));
        let scan_cancel = Arc::new(AtomicBool::new(false));
        let scan_running = Arc::new(AtomicBool::new(false));

        let state = Arc::new(Self {
            db,
            artwork_cache_dir,
            progress,
            events,
            scan_cancel,
            scan_running,
            watcher: Mutex::new(None),
        });

        if config.enable_watcher {
            let weak = Arc::downgrade(&state);
            let watcher_events = Arc::clone(&state.events);
            let mut w = FolderWatcher::start(
                Arc::new(move || {
                    if let Some(s) = weak.upgrade() {
                        s.start_scan_async();
                    }
                }),
                watcher_events,
            );
            if let Ok(guard) = state.db.lock() {
                if let Ok(folders) = guard.get_watched_folders() {
                    let paths: Vec<String> = folders
                        .into_iter()
                        .filter(|f| f.enabled)
                        .map(|f| f.path)
                        .collect();
                    w.sync_paths(&paths);
                }
            }
            if let Ok(mut wg) = state.watcher.lock() {
                *wg = Some(w);
            }
        }

        Ok(state)
    }

    pub fn sync_watcher(&self) {
        let paths: Vec<String> = self
            .db
            .lock()
            .ok()
            .and_then(|g| g.get_watched_folders().ok())
            .unwrap_or_default()
            .into_iter()
            .filter(|f| f.enabled)
            .map(|f| f.path)
            .collect();
        if let Ok(mut wg) = self.watcher.lock() {
            if let Some(w) = wg.as_mut() {
                w.sync_paths(&paths);
            }
        }
    }

    pub fn start_scan_async(&self) -> bool {
        if self
            .scan_running
            .compare_exchange(false, true, Ordering::SeqCst, Ordering::SeqCst)
            .is_err()
        {
            return false;
        }
        self.scan_cancel.store(false, Ordering::Relaxed);
        let db = Arc::clone(&self.db);
        let cache = self.artwork_cache_dir.clone();
        let progress = Arc::clone(&self.progress);
        let events = Arc::clone(&self.events);
        let cancel = Arc::clone(&self.scan_cancel);
        let running = Arc::clone(&self.scan_running);

        std::thread::Builder::new()
            .name("cadence-library-scanner".to_string())
            .spawn(move || {
                let _ = run_scan_sync(&db, &cache, &progress, &events, &cancel);
                running.store(false, Ordering::SeqCst);
            })
            .ok();
        true
    }

    pub fn scan_sync(&self) -> ScanProgress {
        self.scan_cancel.store(false, Ordering::Relaxed);
        run_scan_sync(
            &self.db,
            &self.artwork_cache_dir,
            &self.progress,
            &self.events,
            &self.scan_cancel,
        )
    }

    pub fn poll_events(&self) -> Vec<BackendEvent> {
        self.events
            .lock()
            .map(|mut e| std::mem::take(&mut *e))
            .unwrap_or_default()
    }

    pub fn shutdown(&self) {
        self.scan_cancel.store(true, Ordering::Relaxed);
        if let Ok(mut wg) = self.watcher.lock() {
            wg.take();
        }
    }

    pub fn dispatch(&self, method: &str, args: &Value) -> Result<Value, BackendError> {
        match method {
            "ping" => Ok(json!({ "status": "ok", "version": env!("CARGO_PKG_VERSION") })),
            "get_library_summary" => Ok(serde_json::to_value(self.db.lock().unwrap().get_library_summary()?)?),
            "get_songs" => {
                let sort = args.get("sort").and_then(|v| v.as_str()).unwrap_or("title");
                let limit = args.get("limit").and_then(|v| v.as_i64());
                Ok(serde_json::to_value(self.db.lock().unwrap().get_songs(sort, limit)?)?)
            }
            "get_albums" => {
                let sort = args.get("sort").and_then(|v| v.as_str()).unwrap_or("title");
                Ok(serde_json::to_value(self.db.lock().unwrap().get_albums(sort)?)?)
            }
            "get_album_songs" => {
                let album = req_str(args, "album")?;
                let artist = args.get("artist").and_then(|v| v.as_str()).unwrap_or("");
                Ok(serde_json::to_value(self.db.lock().unwrap().get_album_songs(album, artist)?)?)
            }
            "get_artists" => {
                let sort = args.get("sort").and_then(|v| v.as_str()).unwrap_or("name");
                Ok(serde_json::to_value(self.db.lock().unwrap().get_artists(sort)?)?)
            }
            "get_artist_detail" => {
                let name = req_str(args, "name")?;
                Ok(serde_json::to_value(self.db.lock().unwrap().get_artist_detail(name)?)?)
            }
            "get_genres" => Ok(serde_json::to_value(self.db.lock().unwrap().get_genres()?)?),
            "get_genre_songs" => {
                let genre = req_str(args, "genre")?;
                Ok(serde_json::to_value(self.db.lock().unwrap().get_genre_songs(genre)?)?)
            }
            "get_folders" => Ok(serde_json::to_value(self.db.lock().unwrap().get_folders()?)?),
            "get_folder_songs" => {
                let path = req_str(args, "path")?;
                Ok(serde_json::to_value(self.db.lock().unwrap().get_folder_songs(path)?)?)
            }
            "get_watched_folders" => Ok(serde_json::to_value(self.db.lock().unwrap().get_watched_folders()?)?),
            "add_folder" => {
                let path = req_str(args, "path")?;
                let folder = self.db.lock().unwrap().add_folder(path)?;
                self.sync_watcher();
                let start_scan = args.get("scan").and_then(|v| v.as_bool()).unwrap_or(true);
                if start_scan {
                    self.start_scan_async();
                }
                Ok(serde_json::to_value(folder)?)
            }
            "remove_folder" => {
                let path = req_str(args, "path")?;
                let removed = self.db.lock().unwrap().remove_folder(path)?;
                self.sync_watcher();
                if let Ok(mut ev) = self.events.lock() {
                    ev.push(BackendEvent::LibraryChanged {
                        reason: "folder_removed".to_string(),
                    });
                }
                Ok(json!({ "removed_songs": removed }))
            }
            "start_scan" => {
                let sync_mode = args.get("sync").and_then(|v| v.as_bool()).unwrap_or(false);
                if sync_mode {
                    let progress = self.scan_sync();
                    Ok(serde_json::to_value(progress)?)
                } else {
                    let started = self.start_scan_async();
                    Ok(json!({ "started": started }))
                }
            }
            "get_scan_status" => {
                let p = self.progress.lock().map(|g| g.clone()).unwrap_or_default();
                Ok(serde_json::to_value(p)?)
            }
            "get_playlists" => Ok(serde_json::to_value(self.db.lock().unwrap().get_playlists()?)?),
            "get_playlist_songs" => {
                let id = req_str(args, "playlist_id")?;
                Ok(serde_json::to_value(self.db.lock().unwrap().get_playlist_songs(id)?)?)
            }
            "create_playlist" => {
                let name = req_str(args, "name")?;
                let song_ids = opt_str_vec(args, "song_ids");
                let color = args.get("cover_color_argb").and_then(|v| v.as_i64());
                Ok(serde_json::to_value(self.db.lock().unwrap().create_playlist(name, &song_ids, color)?)?)
            }
            "rename_playlist" => {
                let id = req_str(args, "playlist_id")?;
                let name = req_str(args, "name")?;
                self.db.lock().unwrap().rename_playlist(id, name)?;
                Ok(json!({ "ok": true }))
            }
            "delete_playlist" => {
                let id = req_str(args, "playlist_id")?;
                self.db.lock().unwrap().delete_playlist(id)?;
                Ok(json!({ "ok": true }))
            }
            "add_songs_to_playlist" => {
                let id = req_str(args, "playlist_id")?;
                let song_ids = opt_str_vec(args, "song_ids");
                self.db.lock().unwrap().add_songs_to_playlist(id, &song_ids)?;
                Ok(json!({ "ok": true }))
            }
            "remove_song_from_playlist" => {
                let id = req_str(args, "playlist_id")?;
                let song_id = req_str(args, "song_id")?;
                self.db.lock().unwrap().remove_song_from_playlist(id, song_id)?;
                Ok(json!({ "ok": true }))
            }
            "reorder_playlist" => {
                let id = req_str(args, "playlist_id")?;
                let song_ids = opt_str_vec(args, "song_ids");
                self.db.lock().unwrap().reorder_playlist(id, &song_ids)?;
                Ok(json!({ "ok": true }))
            }
            "toggle_favorite" => {
                let song_id = req_str(args, "song_id")?;
                let fav = self.db.lock().unwrap().toggle_favorite(song_id)?;
                Ok(json!({ "is_favorite": fav }))
            }
            "get_favorites" => Ok(serde_json::to_value(self.db.lock().unwrap().get_favorites()?)?),
            "record_play" => {
                let song_id = req_str(args, "song_id")?;
                let duration_ms = args.get("duration_ms").and_then(|v| v.as_i64()).unwrap_or(0);
                self.db.lock().unwrap().record_play(song_id, duration_ms)?;
                Ok(json!({ "ok": true }))
            }
            "get_stats" => Ok(serde_json::to_value(self.db.lock().unwrap().get_stats()?)?),
            "get_mixes" => Ok(serde_json::to_value(self.db.lock().unwrap().get_mixes()?)?),
            "search" => {
                let query = args.get("query").and_then(|v| v.as_str()).unwrap_or("");
                Ok(serde_json::to_value(self.db.lock().unwrap().search(query)?)?)
            }
            "get_lyrics" => {
                let song_id = req_str(args, "song_id")?;
                Ok(serde_json::to_value(self.db.lock().unwrap().get_lyrics(song_id)?)?)
            }
            "save_lyrics" => {
                let song_id = req_str(args, "song_id")?;
                let text = req_str(args, "text")?;
                let is_synced = args.get("is_synced").and_then(|v| v.as_bool()).unwrap_or(false);
                self.db.lock().unwrap().save_lyrics(song_id, text, is_synced)?;
                Ok(json!({ "ok": true }))
            }
            "get_settings" => Ok(Value::Object(self.db.lock().unwrap().get_all_settings()?)),
            "set_setting" => {
                let key = req_str(args, "key")?;
                let value = args.get("value").cloned().unwrap_or(Value::Null);
                self.db.lock().unwrap().set_setting(key, &value)?;
                Ok(json!({ "ok": true }))
            }
            "save_playback_session" => {
                let session: PlaybackSession = serde_json::from_value(args.clone())?;
                self.db.lock().unwrap().save_playback_session(&session)?;
                Ok(json!({ "ok": true }))
            }
            "load_playback_session" => {
                Ok(serde_json::to_value(self.db.lock().unwrap().load_playback_session()?)?)
            }
            "verify_files_exist" => {
                let paths = opt_str_vec(args, "paths");
                let mut map = serde_json::Map::new();
                for p in paths {
                    map.insert(p.clone(), Value::Bool(Path::new(&p).is_file()));
                }
                Ok(Value::Object(map))
            }
            "import_files" => {
                let paths = opt_str_vec(args, "paths");
                let mut imported = Vec::new();
                for p in paths {
                    if let Some(track) = crate::metadata::extract_track_metadata(Path::new(&p), &self.artwork_cache_dir) {
                        if self.db.lock().unwrap().upsert_track(&track).is_ok() {
                            imported.push(track.id);
                        }
                    }
                }
                if !imported.is_empty() {
                    if let Ok(mut ev) = self.events.lock() {
                        ev.push(BackendEvent::LibraryChanged {
                            reason: "files_imported".to_string(),
                        });
                    }
                }
                Ok(json!({ "imported_ids": imported }))
            }
            "poll_events" => Ok(serde_json::to_value(self.poll_events())?),
            other => Err(BackendError::InvalidArgument(format!("Unknown method: {other}"))),
        }
    }
}

fn req_str<'a>(args: &'a Value, key: &str) -> Result<&'a str, BackendError> {
    args.get(key)
        .and_then(|v| v.as_str())
        .ok_or_else(|| BackendError::InvalidArgument(format!("Missing string argument '{key}'")))
}

fn opt_str_vec(args: &Value, key: &str) -> Vec<String> {
    args.get(key)
        .and_then(|v| v.as_array())
        .map(|arr| {
            arr.iter()
                .filter_map(|v| v.as_str().map(|s| s.to_string()))
                .collect()
        })
        .unwrap_or_default()
}
