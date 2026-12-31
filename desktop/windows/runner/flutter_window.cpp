#include "flutter_window.h"

#include <dwmapi.h>

#include <cmath>
#include <optional>
#include <string>

#include "flutter/generated_plugin_registrant.h"

namespace {

constexpr DWORD kDwmUseImmersiveDarkMode = 20;

std::wstring Utf8ToWide(const std::string& utf8) {
  if (utf8.empty()) return std::wstring();
  int len = MultiByteToWideChar(CP_UTF8, 0, utf8.data(),
                                static_cast<int>(utf8.size()), nullptr, 0);
  if (len <= 0) return std::wstring();
  std::wstring out(static_cast<size_t>(len), L'\0');
  MultiByteToWideChar(CP_UTF8, 0, utf8.data(), static_cast<int>(utf8.size()),
                      out.data(), len);
  return out;
}

bool GetBool(const flutter::EncodableMap& map, const char* key,
             bool fallback = false) {
  auto it = map.find(flutter::EncodableValue(key));
  if (it != map.end()) {
    if (const auto* b = std::get_if<bool>(&it->second)) return *b;
  }
  return fallback;
}

}  // namespace

FlutterWindow::FlutterWindow(const flutter::DartProject& project,
                             std::vector<std::string> startup_args)
    : project_(project), startup_args_(std::move(startup_args)) {}

FlutterWindow::~FlutterWindow() {}

bool FlutterWindow::OnCreate() {
  if (!Win32Window::OnCreate()) {
    return false;
  }

  RECT frame = GetClientArea();
  flutter_controller_ = std::make_unique<flutter::FlutterViewController>(
      frame.right - frame.left, frame.bottom - frame.top, project_);
  if (!flutter_controller_->engine() || !flutter_controller_->view()) {
    return false;
  }
  RegisterPlugins(flutter_controller_->engine());
  SetChildContent(flutter_controller_->view()->GetNativeWindow());

  SetupChannels();

  // Only show window when not running headless smoke tests
  bool is_smoke = false;
  for (const auto& a : startup_args_) {
    if (a.rfind("--smoke-test", 0) == 0) {
      is_smoke = true;
      break;
    }
  }
  if (!is_smoke) {
    flutter_controller_->engine()->SetNextFrameCallback([&]() {
      this->Show();
    });
    flutter_controller_->ForceRedraw();
  }

  return true;
}

void FlutterWindow::SetupChannels() {
  auto* messenger = flutter_controller_->engine()->messenger();

  taskbar_controls_ = std::make_unique<TaskbarControls>(
      GetHandle(), [this](const char* action) {
        if (taskbar_channel_) {
          taskbar_channel_->InvokeMethod(
              "button",
              std::make_unique<flutter::EncodableValue>(std::string(action)));
        }
      });

  taskbar_channel_ =
      std::make_unique<flutter::MethodChannel<flutter::EncodableValue>>(
          messenger, "com.lostf1sh.cadence/taskbar",
          &flutter::StandardMethodCodec::GetInstance());

  taskbar_channel_->SetMethodCallHandler(
      [this](const flutter::MethodCall<flutter::EncodableValue>& call,
             std::unique_ptr<flutter::MethodResult<flutter::EncodableValue>>
                 result) {
        if (call.method_name() == "update" && taskbar_controls_) {
          if (const auto* map =
                  std::get_if<flutter::EncodableMap>(call.arguments())) {
            TaskbarPlaybackState st;
            st.visible = GetBool(*map, "visible");
            st.playing = GetBool(*map, "playing");
            st.toggle = GetBool(*map, "toggle");
            st.previous = GetBool(*map, "previous");
            st.next = GetBool(*map, "next");
            st.toggle_label = st.playing ? L"Pause" : L"Play";
            taskbar_controls_->Update(std::move(st));

            auto pit = map->find(flutter::EncodableValue("progress"));
            if (pit != map->end()) {
              if (const auto* d = std::get_if<double>(&pit->second)) {
                if (*d >= 0.0 && *d <= 1.0) {
                  taskbar_controls_->SetProgress(
                      st.playing ? TBPF_NORMAL : TBPF_PAUSED,
                      static_cast<int>(std::round(*d * 100.0)));
                } else {
                  taskbar_controls_->SetProgress(TBPF_NOPROGRESS, 0);
                }
              }
            }
          }
          result->Success();
          return;
        }
        result->NotImplemented();
      });

  window_channel_ =
      std::make_unique<flutter::MethodChannel<flutter::EncodableValue>>(
          messenger, "com.lostf1sh.cadence/window",
          &flutter::StandardMethodCodec::GetInstance());

  window_channel_->SetMethodCallHandler(
      [this](const flutter::MethodCall<flutter::EncodableValue>& call,
             std::unique_ptr<flutter::MethodResult<flutter::EncodableValue>>
                 result) {
        const auto& method = call.method_name();
        if (method == "setTitle") {
          if (const auto* map =
                  std::get_if<flutter::EncodableMap>(call.arguments())) {
            auto it = map->find(flutter::EncodableValue("title"));
            if (it != map->end()) {
              if (const auto* title = std::get_if<std::string>(&it->second)) {
                SetWindowTextW(GetHandle(), Utf8ToWide(*title).c_str());
              }
            }
          }
          result->Success();
          return;
        }
        if (method == "setDarkTitleBar") {
          bool dark = true;
          if (const auto* map =
                  std::get_if<flutter::EncodableMap>(call.arguments())) {
            dark = GetBool(*map, "dark", true);
          }
          BOOL value = dark ? TRUE : FALSE;
          DwmSetWindowAttribute(GetHandle(), kDwmUseImmersiveDarkMode, &value,
                                sizeof(value));
          result->Success();
          return;
        }
        if (method == "setFullscreen") {
          bool enabled = false;
          if (const auto* map =
                  std::get_if<flutter::EncodableMap>(call.arguments())) {
            enabled = GetBool(*map, "enabled", false);
          }
          SetFullscreen(enabled);
          result->Success();
          return;
        }
        if (method == "getArgs") {
          flutter::EncodableList list;
          for (const auto& a : startup_args_) {
            list.emplace_back(a);
          }
          result->Success(flutter::EncodableValue(list));
          return;
        }
        result->NotImplemented();
      });
}

void FlutterWindow::SetFullscreen(bool enabled) {
  if (is_fullscreen_ == enabled) return;
  HWND hwnd = GetHandle();
  if (enabled) {
    saved_style_ = static_cast<DWORD>(GetWindowLongPtr(hwnd, GWL_STYLE));
    GetWindowRect(hwnd, &saved_rect_);
    MONITORINFO mi = {};
    mi.cbSize = sizeof(mi);
    if (GetMonitorInfo(MonitorFromWindow(hwnd, MONITOR_DEFAULTTONEAREST), &mi)) {
      SetWindowLongPtr(hwnd, GWL_STYLE,
                       saved_style_ & ~WS_OVERLAPPEDWINDOW);
      SetWindowPos(hwnd, HWND_TOP, mi.rcMonitor.left, mi.rcMonitor.top,
                   mi.rcMonitor.right - mi.rcMonitor.left,
                   mi.rcMonitor.bottom - mi.rcMonitor.top,
                   SWP_NOOWNERZORDER | SWP_FRAMECHANGED);
      is_fullscreen_ = true;
    }
  } else {
    SetWindowLongPtr(hwnd, GWL_STYLE, saved_style_);
    SetWindowPos(hwnd, nullptr, saved_rect_.left, saved_rect_.top,
                 saved_rect_.right - saved_rect_.left,
                 saved_rect_.bottom - saved_rect_.top,
                 SWP_NOZORDER | SWP_NOOWNERZORDER | SWP_FRAMECHANGED);
    is_fullscreen_ = false;
  }
}

void FlutterWindow::OnDestroy() {
  taskbar_controls_.reset();
  taskbar_channel_.reset();
  window_channel_.reset();
  flutter_controller_.reset();
  Win32Window::OnDestroy();
}

LRESULT FlutterWindow::MessageHandler(HWND hwnd, UINT const message,
                                      WPARAM const wparam,
                                      LPARAM const lparam) noexcept {
  if (taskbar_controls_ && taskbar_controls_->HandleMessage(message, wparam)) {
    return 0;
  }

  if (flutter_controller_) {
    std::optional<LRESULT> result =
        flutter_controller_->HandleTopLevelWindowProc(hwnd, message, wparam,
                                                      lparam);
    if (result) {
      return *result;
    }
  }

  switch (message) {
    case WM_FONTCHANGE:
      if (flutter_controller_) {
        flutter_controller_->engine()->ReloadSystemFonts();
      }
      break;
  }

  return Win32Window::MessageHandler(hwnd, message, wparam, lparam);
}
