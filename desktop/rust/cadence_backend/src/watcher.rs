#![forbid(unsafe_code)]

use crate::models::BackendEvent;
use notify::{Event, RecommendedWatcher, RecursiveMode, Watcher};
use std::path::Path;
use std::sync::atomic::{AtomicBool, Ordering};
use std::sync::{mpsc, Arc, Mutex};
use std::thread::JoinHandle;
use std::time::{Duration, Instant};

pub struct FolderWatcher {
    watcher: Option<RecommendedWatcher>,
    watched_paths: Vec<String>,
    stop_flag: Arc<AtomicBool>,
    worker: Option<JoinHandle<()>>,
}

impl FolderWatcher {
    pub fn start(
        on_change: Arc<dyn Fn() + Send + Sync>,
        events: Arc<Mutex<Vec<BackendEvent>>>,
    ) -> Self {
        let stop_flag = Arc::new(AtomicBool::new(false));
        let (tx, rx) = mpsc::channel::<notify::Result<Event>>();

        let watcher = notify::recommended_watcher(move |res| {
            let _ = tx.send(res);
        })
        .map_err(|e| {
            if let Ok(mut ev) = events.lock() {
                ev.push(BackendEvent::WatcherError {
                    message: e.to_string(),
                });
            }
        })
        .ok();

        let worker_stop = Arc::clone(&stop_flag);
        let worker = std::thread::Builder::new()
            .name("cadence-folder-watcher".to_string())
            .spawn(move || {
                let mut pending_since: Option<Instant> = None;
                let debounce = Duration::from_millis(1500);
                while !worker_stop.load(Ordering::Relaxed) {
                    match rx.recv_timeout(Duration::from_millis(300)) {
                        Ok(Ok(ev)) => {
                            if matches!(
                                ev.kind,
                                notify::EventKind::Create(_)
                                    | notify::EventKind::Modify(_)
                                    | notify::EventKind::Remove(_)
                            ) {
                                pending_since = Some(Instant::now());
                            }
                        }
                        Ok(Err(_)) => {}
                        Err(mpsc::RecvTimeoutError::Timeout) => {}
                        Err(mpsc::RecvTimeoutError::Disconnected) => break,
                    }
                    if let Some(since) = pending_since {
                        if since.elapsed() >= debounce {
                            pending_since = None;
                            on_change();
                        }
                    }
                }
            })
            .ok();

        Self {
            watcher,
            watched_paths: Vec::new(),
            stop_flag,
            worker,
        }
    }

    pub fn sync_paths(&mut self, paths: &[String]) {
        let Some(watcher) = self.watcher.as_mut() else {
            return;
        };
        for old in &self.watched_paths {
            if !paths.contains(old) {
                let _ = watcher.unwatch(Path::new(old));
            }
        }
        for p in paths {
            if !self.watched_paths.contains(p) && Path::new(p).is_dir() {
                let _ = watcher.watch(Path::new(p), RecursiveMode::Recursive);
            }
        }
        self.watched_paths = paths.to_vec();
    }
}

impl Drop for FolderWatcher {
    fn drop(&mut self) {
        self.stop_flag.store(true, Ordering::Relaxed);
        self.watcher.take();
        if let Some(handle) = self.worker.take() {
            let _ = handle.join();
        }
    }
}
