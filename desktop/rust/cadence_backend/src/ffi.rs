//! Panic-safe C ABI boundary for dart:ffi. This is the only module in
//! `cadence_backend` permitted to contain `unsafe` blocks.

use crate::dispatch::BackendState;
use crate::models::BackendConfig;
use serde_json::{json, Value};
use std::ffi::{CStr, CString};
use std::os::raw::c_char;
use std::sync::{Arc, Mutex};

static GLOBAL_STATE: Mutex<Option<Arc<BackendState>>> = Mutex::new(None);

fn to_c_string(s: String) -> *mut c_char {
    CString::new(s)
        .unwrap_or_else(|_| CString::new(r#"{"ok":false,"error":"NUL byte in response"}"#).unwrap())
        .into_raw()
}

fn err_json(msg: &str) -> *mut c_char {
    to_c_string(json!({ "ok": false, "error": msg }).to_string())
}

/// Initializes the Cadence Rust backend. Returns 0 on success, non-zero on error.
///
/// # Safety
/// `config_json` must be a valid NUL-terminated UTF-8 string.
#[no_mangle]
pub unsafe extern "C" fn cadence_init(config_json: *const c_char) -> i32 {
    let result = std::panic::catch_unwind(|| {
        if config_json.is_null() {
            return -1;
        }
        let raw = unsafe { CStr::from_ptr(config_json) }.to_str().ok();
        let Some(raw) = raw else { return -2 };
        let Ok(config) = serde_json::from_str::<BackendConfig>(raw) else {
            return -3;
        };
        match BackendState::init(config) {
            Ok(state) => {
                if let Ok(mut guard) = GLOBAL_STATE.lock() {
                    if let Some(prev) = guard.replace(state) {
                        prev.shutdown();
                    }
                    0
                } else {
                    -4
                }
            }
            Err(_) => -5,
        }
    });
    result.unwrap_or(-99)
}

/// Dispatches a JSON RPC call synchronously and returns a heap-allocated UTF-8
/// JSON string (`{"ok":true,"data":...}` or `{"ok":false,"error":"..."}`).
/// Caller must free the returned pointer with `cadence_free_string`.
///
/// # Safety
/// `method` and `args_json` must be valid NUL-terminated UTF-8 strings (or NULL for empty args).
#[no_mangle]
pub unsafe extern "C" fn cadence_call_sync(
    method: *const c_char,
    args_json: *const c_char,
) -> *mut c_char {
    let result = std::panic::catch_unwind(|| {
        if method.is_null() {
            return err_json("Method pointer is null");
        }
        let method_str = match unsafe { CStr::from_ptr(method) }.to_str() {
            Ok(s) => s,
            Err(_) => return err_json("Method is not valid UTF-8"),
        };
        let args_val: Value = if args_json.is_null() {
            Value::Object(Default::default())
        } else {
            let s = match unsafe { CStr::from_ptr(args_json) }.to_str() {
                Ok(s) => s,
                Err(_) => return err_json("Arguments are not valid UTF-8"),
            };
            if s.trim().is_empty() {
                Value::Object(Default::default())
            } else {
                match serde_json::from_str(s) {
                    Ok(v) => v,
                    Err(e) => return err_json(&format!("Invalid JSON arguments: {e}")),
                }
            }
        };

        let state = GLOBAL_STATE
            .lock()
            .ok()
            .and_then(|g| g.clone());
        let Some(state) = state else {
            return err_json("Backend not initialized");
        };

        match state.dispatch(method_str, &args_val) {
            Ok(data) => to_c_string(json!({ "ok": true, "data": data }).to_string()),
            Err(err) => err_json(&err.to_string()),
        }
    });
    result.unwrap_or_else(|_| err_json("Rust backend panic intercepted"))
}

/// Drains queued backend events as a UTF-8 JSON array.
/// Caller must free the returned pointer with `cadence_free_string`.
#[no_mangle]
pub extern "C" fn cadence_poll_events() -> *mut c_char {
    let result = std::panic::catch_unwind(|| {
        let state = GLOBAL_STATE.lock().ok().and_then(|g| g.clone());
        let Some(state) = state else {
            return to_c_string("[]".to_string());
        };
        let events = state.poll_events();
        to_c_string(serde_json::to_string(&events).unwrap_or_else(|_| "[]".to_string()))
    });
    result.unwrap_or_else(|_| to_c_string("[]".to_string()))
}

/// Stops background threads and releases the SQLite connection cleanly.
#[no_mangle]
pub extern "C" fn cadence_shutdown() {
    let _ = std::panic::catch_unwind(|| {
        if let Ok(mut guard) = GLOBAL_STATE.lock() {
            if let Some(state) = guard.take() {
                state.shutdown();
            }
        }
    });
}

/// Frees a string returned by `cadence_call_sync` or `cadence_poll_events`.
///
/// # Safety
/// `ptr` must be NULL or a pointer previously returned by this library and freed at most once.
#[no_mangle]
pub unsafe extern "C" fn cadence_free_string(ptr: *mut c_char) {
    if !ptr.is_null() {
        let _ = std::panic::catch_unwind(|| {
            drop(unsafe { CString::from_raw(ptr) });
        });
    }
}
