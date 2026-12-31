#![forbid(unsafe_code)]

use crate::db::{normalize_path_key, now_ms, Database};
use crate::metadata::{extract_track_metadata, file_modified_ms, is_supported_audio_file};
use crate::models::{BackendEvent, ScanProgress};
use std::collections::HashSet;
use std::path::{Path, PathBuf};
use std::sync::atomic::{AtomicBool, Ordering};
use std::sync::{Arc, Mutex};
use walkdir::WalkDir;

pub fn run_scan_sync(
    db: &Arc<Mutex<Database>>,
    artwork_cache_dir: &Path,
    progress_state: &Arc<Mutex<ScanProgress>>,
    events: &Arc<Mutex<Vec<BackendEvent>>>,
    cancel: &Arc<AtomicBool>,
) -> ScanProgress {
    let folders: Vec<String> = {
        let guard = match db.lock() {
            Ok(g) => g,
            Err(_) => return ScanProgress::default(),
        };
        guard
            .get_watched_folders()
            .unwrap_or_default()
            .into_iter()
            .filter(|f| f.enabled)
            .map(|f| f.path)
            .collect()
    };

    let existing = {
        let guard = match db.lock() {
            Ok(g) => g,
            Err(_) => return ScanProgress::default(),
        };
        guard.get_existing_file_signatures().unwrap_or_default()
    };

    // Collect candidate audio files first for accurate total progress
    let mut files: Vec<PathBuf> = Vec::new();
    let mut active_keys: HashSet<String> = HashSet::new();
    for root in &folders {
        let root_path = Path::new(root);
        if !root_path.is_dir() {
            continue;
        }
        for entry in WalkDir::new(root_path)
            .follow_links(false)
            .into_iter()
            .filter_map(|e| e.ok())
        {
            if cancel.load(Ordering::Relaxed) {
                break;
            }
            let p = entry.path();
            if p.is_file() && is_supported_audio_file(p) {
                let key = normalize_path_key(&p.to_string_lossy());
                if active_keys.insert(key) {
                    files.push(p.to_path_buf());
                }
            }
        }
    }

    let mut progress = ScanProgress {
        scanning: true,
        total_files: files.len() as u64,
        ..Default::default()
    };
    push_progress(progress_state, events, &progress);

    for (idx, path) in files.iter().enumerate() {
        if cancel.load(Ordering::Relaxed) {
            break;
        }
        let path_str = path.to_string_lossy().into_owned();
        let key = normalize_path_key(&path_str);
        progress.scanned_files = (idx + 1) as u64;
        progress.current_path = path_str.clone();

        let meta = match std::fs::metadata(path) {
            Ok(m) => m,
            Err(_) => {
                progress.errors += 1;
                continue;
            }
        };
        let fsize = meta.len() as i64;
        let mod_ms = file_modified_ms(&meta);

        if let Some((prev_size, prev_mod, _)) = existing.get(&key) {
            if *prev_size == fsize && *prev_mod == mod_ms {
                progress.skipped_unchanged += 1;
                if idx % 20 == 0 {
                    push_progress(progress_state, events, &progress);
                }
                continue;
            }
        }

        match extract_track_metadata(path, artwork_cache_dir) {
            Some(track) => {
                if let Ok(mut guard) = db.lock() {
                    if guard.upsert_track(&track).is_ok() {
                        progress.added_or_updated += 1;
                    } else {
                        progress.errors += 1;
                    }
                }
            }
            None => {
                progress.errors += 1;
            }
        }

        if idx % 5 == 0 {
            push_progress(progress_state, events, &progress);
        }
    }

    if !cancel.load(Ordering::Relaxed) {
        if let Ok(mut guard) = db.lock() {
            match guard.prune_missing_in_roots(&active_keys, &folders) {
                Ok(removed) => progress.removed_missing = removed,
                Err(e) => progress.last_error = Some(e.to_string()),
            }
        }
    }

    progress.scanning = false;
    progress.current_path.clear();
    progress.last_completed_ms = Some(now_ms());
    push_progress(progress_state, events, &progress);

    if let Ok(mut ev) = events.lock() {
        ev.push(BackendEvent::LibraryChanged {
            reason: "scan_completed".to_string(),
        });
    }
    progress
}

fn push_progress(
    progress_state: &Arc<Mutex<ScanProgress>>,
    events: &Arc<Mutex<Vec<BackendEvent>>>,
    progress: &ScanProgress,
) {
    if let Ok(mut p) = progress_state.lock() {
        *p = progress.clone();
    }
    if let Ok(mut ev) = events.lock() {
        // Coalesce pending scan_progress events so the UI never backs up
        ev.retain(|e| !matches!(e, BackendEvent::ScanProgress { .. }));
        ev.push(BackendEvent::ScanProgress {
            progress: progress.clone(),
        });
    }
}
