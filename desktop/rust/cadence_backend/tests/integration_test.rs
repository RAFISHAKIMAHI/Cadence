use cadence_backend::dispatch::BackendState;
use cadence_backend::ffi::{
    cadence_call_sync, cadence_free_string, cadence_init, cadence_poll_events, cadence_shutdown,
};
use cadence_backend::models::BackendConfig;
use serde_json::{json, Value};
use std::ffi::{CStr, CString};
use std::path::Path;
use tempfile::TempDir;

fn write_test_wav(path: &Path, freq_hz: f32, duration_secs: f32) {
    let spec = hound::WavSpec {
        channels: 2,
        sample_rate: 44100,
        bits_per_sample: 16,
        sample_format: hound::SampleFormat::Int,
    };
    let mut writer = hound::WavWriter::create(path, spec).unwrap();
    let samples = (44100.0 * duration_secs) as usize;
    for t in 0..samples {
        let s = (t as f32 * freq_hz * 2.0 * std::f32::consts::PI / 44100.0).sin();
        let val = (s * 12000.0) as i16;
        writer.write_sample(val).unwrap();
        writer.write_sample(val).unwrap();
    }
    writer.finalize().unwrap();
}

#[test]
fn end_to_end_library_scan_search_playlists_stats_and_persistence() {
    let tmp = TempDir::new().unwrap();
    let data_dir = tmp.path().join("data");
    let music_dir = tmp.path().join("music");
    let album_dir = music_dir.join("Midnight Echoes");
    std::fs::create_dir_all(&album_dir).unwrap();

    let wav1 = album_dir.join("01 Starlight.wav");
    let wav2 = album_dir.join("02 Drift.wav");
    let lrc1 = album_dir.join("01 Starlight.lrc");
    let corrupt = album_dir.join("broken.flac");
    write_test_wav(&wav1, 440.0, 0.5);
    write_test_wav(&wav2, 523.25, 0.8);
    std::fs::write(&lrc1, "[00:00.00] Hello world\n[00:01.50] Starlight fades\n").unwrap();
    std::fs::write(&corrupt, b"not a valid flac file").unwrap();

    let state = BackendState::init(BackendConfig {
        data_dir: data_dir.to_string_lossy().into_owned(),
        artwork_cache_dir: None,
        enable_watcher: false,
    })
    .unwrap();

    state
        .dispatch("add_folder", &json!({ "path": music_dir, "scan": false }))
        .unwrap();
    let scan = state.dispatch("start_scan", &json!({ "sync": true })).unwrap();
    assert_eq!(scan["total_files"].as_u64(), Some(3));
    assert_eq!(scan["added_or_updated"].as_u64(), Some(3));

    // Second scan should skip unchanged files
    let scan2 = state.dispatch("start_scan", &json!({ "sync": true })).unwrap();
    assert_eq!(scan2["skipped_unchanged"].as_u64(), Some(3));
    assert_eq!(scan2["added_or_updated"].as_u64(), Some(0));

    let songs = state.dispatch("get_songs", &json!({ "sort": "title" })).unwrap();
    let song_arr = songs.as_array().unwrap();
    assert_eq!(song_arr.len(), 3);

    let starlight = song_arr
        .iter()
        .find(|s| s["title"].as_str().unwrap().contains("Starlight"))
        .unwrap();
    let starlight_id = starlight["id"].as_str().unwrap().to_string();
    assert_eq!(starlight["has_lyrics"], true);

    let lyrics = state
        .dispatch("get_lyrics", &json!({ "song_id": starlight_id }))
        .unwrap();
    assert_eq!(lyrics["is_synced"], true);
    assert!(lyrics["lyrics_text"].as_str().unwrap().contains("Starlight fades"));

    // Search via FTS5
    let found = state
        .dispatch("search", &json!({ "query": "star" }))
        .unwrap();
    assert_eq!(found["songs"].as_array().unwrap().len(), 1);

    // Favorites & engagement stats
    let fav = state
        .dispatch("toggle_favorite", &json!({ "song_id": starlight_id }))
        .unwrap();
    assert_eq!(fav["is_favorite"], true);
    state
        .dispatch("record_play", &json!({ "song_id": starlight_id, "duration_ms": 50000 }))
        .unwrap();
    let stats = state.dispatch("get_stats", &json!({})).unwrap();
    assert_eq!(stats["total_plays"], 1);
    assert_eq!(stats["total_listen_ms"], 50000);

    // Playlists CRUD + reorder
    let pl = state
        .dispatch("create_playlist", &json!({ "name": "Late Night", "song_ids": [starlight_id] }))
        .unwrap();
    let pl_id = pl["id"].as_str().unwrap().to_string();
    state
        .dispatch("rename_playlist", &json!({ "playlist_id": pl_id, "name": "Chill Night" }))
        .unwrap();

    // Settings + playback session persistence
    state
        .dispatch("set_setting", &json!({ "key": "theme_mode", "value": "dark" }))
        .unwrap();
    state
        .dispatch(
            "save_playback_session",
            &json!({
                "queue_song_ids": [starlight_id],
                "current_index": 0,
                "position_ms": 1234,
                "shuffle": true,
                "repeat_mode": "all"
            }),
        )
        .unwrap();
    state.shutdown();
    drop(state);

    // Reopen and verify persistence
    let reopened = BackendState::init(BackendConfig {
        data_dir: data_dir.to_string_lossy().into_owned(),
        artwork_cache_dir: None,
        enable_watcher: false,
    })
    .unwrap();
    let pls = reopened.dispatch("get_playlists", &json!({})).unwrap();
    assert_eq!(pls[0]["name"], "Chill Night");
    let settings = reopened.dispatch("get_settings", &json!({})).unwrap();
    assert_eq!(settings["theme_mode"], "dark");
    let session = reopened
        .dispatch("load_playback_session", &json!({}))
        .unwrap();
    assert_eq!(session["position_ms"], 1234);
    assert_eq!(session["shuffle"], true);

    // Delete file and verify pruning on rescan
    std::fs::remove_file(&wav2).unwrap();
    let scan3 = reopened.dispatch("start_scan", &json!({ "sync": true })).unwrap();
    assert_eq!(scan3["removed_missing"].as_u64(), Some(1));
    let summary = reopened.dispatch("get_library_summary", &json!({})).unwrap();
    assert_eq!(summary["song_count"], 2);
}

#[test]
fn c_abi_roundtrip_works_safely() {
    let tmp = TempDir::new().unwrap();
    let cfg = CString::new(
        json!({
            "data_dir": tmp.path(),
            "enable_watcher": false
        })
        .to_string(),
    )
    .unwrap();
    assert_eq!(unsafe { cadence_init(cfg.as_ptr()) }, 0);

    let method = CString::new("ping").unwrap();
    let args = CString::new("{}").unwrap();
    let ptr = unsafe { cadence_call_sync(method.as_ptr(), args.as_ptr()) };
    assert!(!ptr.is_null());
    let text = unsafe { CStr::from_ptr(ptr) }.to_str().unwrap().to_string();
    unsafe { cadence_free_string(ptr) };
    let val: Value = serde_json::from_str(&text).unwrap();
    assert_eq!(val["ok"], true);
    assert_eq!(val["data"]["version"], "7.0.0");

    let ev_ptr = cadence_poll_events();
    assert!(!ev_ptr.is_null());
    unsafe { cadence_free_string(ev_ptr) };

    cadence_shutdown();
}
