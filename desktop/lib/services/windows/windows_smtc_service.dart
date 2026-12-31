// Adapted from Mornye (https://github.com/mornyeapp/Mornye)
// lib/services/media_session_smtc.dart
// Copyright 2026 zarzet
// SPDX-License-Identifier: LGPL-3.0-only

import 'dart:async';
import 'dart:convert';
import 'dart:io';
import 'dart:math';

import 'package:flutter/foundation.dart';
import 'package:shelf/shelf.dart' as shelf;
import 'package:shelf/shelf_io.dart' as shelf_io;
import 'package:shelf_static/shelf_static.dart';
import 'package:smtc_windows/smtc_windows.dart';

import '../../models/library_models.dart';

/// Integrates Windows System Media Transport Controls (SMTC) via `smtc_windows`
/// and serves local cached album artwork over an ephemeral loopback HTTP server
/// (WinRT `RandomAccessStreamReference.CreateFromUri` rejects `file://` URIs).
class WindowsSmtcService {
  WindowsSmtcService({
    required this.onPlay,
    required this.onPause,
    required this.onNext,
    required this.onPrevious,
    required this.onStop,
  });

  final VoidCallback onPlay;
  final VoidCallback onPause;
  final VoidCallback onNext;
  final VoidCallback onPrevious;
  final VoidCallback onStop;

  SMTCWindows? _smtc;
  StreamSubscription<PressedButton>? _buttonSub;
  HttpServer? _artServer;
  shelf.Handler? _artHandler;
  int _artRevision = 0;
  PlaybackStatus? _lastStatus;
  DateTime _lastTimelineUpdate = DateTime.fromMillisecondsSinceEpoch(0);
  bool _initialized = false;

  Future<void> initialize() async {
    if (_initialized || !Platform.isWindows) return;
    try {
      final smtc = SMTCWindows(
        config: const SMTCConfig(
          fastForwardEnabled: false,
          nextEnabled: true,
          pauseEnabled: true,
          playEnabled: true,
          rewindEnabled: false,
          prevEnabled: true,
          stopEnabled: true,
        ),
      );
      _smtc = smtc;
      _buttonSub = smtc.buttonPressStream.listen((button) {
        switch (button) {
          case PressedButton.play:
            onPlay();
          case PressedButton.pause:
            onPause();
          case PressedButton.next:
            onNext();
          case PressedButton.previous:
            onPrevious();
          case PressedButton.stop:
            onStop();
          default:
            break;
        }
      });
      _initialized = true;
    } catch (e) {
      debugPrint('Windows SMTC unavailable: $e');
    }
  }

  Future<void> updateMetadata(Song? song) async {
    final smtc = _smtc;
    if (smtc == null) return;
    final rev = ++_artRevision;
    _artHandler = null;

    if (song == null) {
      try {
        await smtc.setPlaybackStatus(PlaybackStatus.stopped);
        _lastStatus = PlaybackStatus.stopped;
      } catch (_) {}
      return;
    }

    String? thumbnailUrl;
    final artPath = song.artworkPath;
    if (artPath != null && artPath.isNotEmpty) {
      try {
        final f = File(artPath);
        if (await f.exists() && rev == _artRevision) {
          final server = _artServer ??= await shelf_io.serve(
            (req) {
              final handler = _artHandler;
              if (handler == null || (req.method != 'GET' && req.method != 'HEAD')) {
                return shelf.Response.notFound('');
              }
              return handler(req);
            },
            InternetAddress.loopbackIPv4,
            0,
          );
          if (rev == _artRevision) {
            final rand = Random.secure();
            final token = base64Url.encode(List.generate(18, (_) => rand.nextInt(256)));
            _artHandler = createFileHandler(artPath, url: token);
            thumbnailUrl = 'http://127.0.0.1:${server.port}/$token';
          }
        }
      } catch (e) {
        debugPrint('SMTC art server error: $e');
      }
    }

    if (rev != _artRevision) return;
    try {
      await smtc.updateMetadata(
        MusicMetadata(
          title: song.title,
          artist: song.artist,
          album: song.album,
          thumbnail: thumbnailUrl,
        ),
      );
    } catch (e) {
      debugPrint('SMTC metadata error: $e');
    }
  }

  Future<void> updateState({required bool isPlaying, required bool hasTrack}) async {
    final smtc = _smtc;
    if (smtc == null) return;
    final status = !hasTrack
        ? PlaybackStatus.stopped
        : (isPlaying ? PlaybackStatus.playing : PlaybackStatus.paused);
    if (_lastStatus == status) return;
    _lastStatus = status;
    try {
      await smtc.setPlaybackStatus(status);
    } catch (_) {
      _lastStatus = null;
    }
  }

  Future<void> updateTimeline(Duration position, Duration duration) async {
    final smtc = _smtc;
    if (smtc == null || duration <= Duration.zero) return;
    final now = DateTime.now();
    if (now.difference(_lastTimelineUpdate) < const Duration(seconds: 1)) return;
    _lastTimelineUpdate = now;
    try {
      await smtc.updateTimeline(
        PlaybackTimeline(
          startTimeMs: 0,
          endTimeMs: duration.inMilliseconds,
          positionMs: position.inMilliseconds.clamp(0, duration.inMilliseconds),
          minSeekTimeMs: 0,
          maxSeekTimeMs: duration.inMilliseconds,
        ),
      );
    } catch (_) {}
  }

  Future<void> dispose() async {
    _artRevision++;
    _artHandler = null;
    await _buttonSub?.cancel();
    _buttonSub = null;
    final server = _artServer;
    _artServer = null;
    if (server != null) {
      try {
        await server.close(force: true);
      } catch (_) {}
    }
    try {
      await _smtc?.dispose();
    } catch (_) {}
    _smtc = null;
  }
}
