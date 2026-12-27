# HearLink Mini

**Connecting people through sound** — an open-source charity engineering project.

[English](#english) | [ภาษาไทย](README.th.md) | [Build guide](docs/BUILD.md) | [Bench tests](docs/TEST.md)

> **0.1.0-alpha / EXPERIMENTAL SOURCE ONLY.** Not a medical hearing aid.
> This package has not been compiled or validated on real Android devices or headsets.
> Do not distribute as a ready-to-use hearing aid or test on people until appropriate
> acoustic safety and clinical/engineering review have been completed.

## English

### Mission
Build a free, offline assistive-listening prototype for everyday communication, using
ordinary consumer hardware. No ads, accounts, subscriptions, analytics, cloud processing
or audio recording. The project is open source under Apache-2.0.

### Phase 1 — Start with the equipment already available

No external microphone, USB receiver, or custom hardware is required for the first
proof of concept. The intended setup is:

```text
Speech -> Android phone's built-in microphone
       -> Android audio bridge -> Bluetooth media audio (A2DP)
       -> existing bone-conduction headphones
```

First evaluate whether existing Android software can provide this route in a
controlled bench setup. Record the phone model, Android version and headset model,
actual input/output routes, stability, latency and limitations. Bluetooth media
compatibility is not assumed. Keep the headphones off the head during bench testing;
read [safety and limitations](docs/SAFETY.md) first. No human listening test or
clinical use is authorized by this plan.

If existing software is inadequate, adapt the Kotlin/Jetpack Compose prototype to
explicitly select and verify the built-in microphone and Bluetooth A2DP output,
retaining the existing muted start, digital peak cap, stop-on-route-change,
emergency stop and offline-only design. Do not fall back to the phone speaker.

**Implementation status:** the current source still supports USB microphones only.
Built-in microphone support is the next development target, not an implemented
or tested feature. The USB path documented below is retained for a later phase.

### Existing V0.1.0-alpha source — USB Audio Bridge

```text
Speaker -> clip-on wireless mic -> USB-C receiver (USB Audio Class)
                                      |
                                 Android phone
          AudioRecord -> PCM16 attenuation / digital peak cap -> AudioTrack
                                      |
                          Bluetooth Classic A2DP
                                      |
                         Bone conduction headphones
```

- Android 8.0/API 26 or later; Android 15 SDK for compilation.
- User explicitly selects a USB audio input and paired Bluetooth A2DP output.
- Requests both routes, primes with silence and verifies actual routed device IDs.
- Foreground-only streaming: pausing the Activity, losing audio focus, disconnecting
  a selected device, or detecting route errors stops the session. No auto-restart.
- Starts at zero signal level every time. Adjustable attenuation, smoothed changes,
  digital peak cap, and explicit stop/emergency stop.
- Diagnostics show actual routes, frames submitted to playback, and underruns.
- Bluetooth pairing is handled through Android Settings, not by this app.
- Audio is held in transient buffers only; no Internet permission.
- Only USB_DEVICE/USB_HEADSET input and Bluetooth A2DP output are offered. HFP/SCO,
  BLE Audio, built-in mics, phone speakers and wired playback are intentionally excluded.
- 48 kHz PCM16 mono capture, stereo playback, 10 ms processing blocks. Actual latency
  includes USB, framework, codecs and Bluetooth buffering; no latency claim is made.
- Initial signal cap is an engineering precaution, not a validated sound exposure limit.
  The code intentionally does **not** boost signals above unity in V0.1.

### Existing USB alpha — bench-only build instructions
1. Read [safety and limitations](docs/SAFETY.md).
2. Install Android Studio, SDK 35, JDK 17 and Gradle 8.9; see [build guide](docs/BUILD.md).
3. Build a debug APK, then conduct the [bench test protocol](docs/TEST.md) with the
   headset **off the head**, using a low system media volume.
4. Pair the headset in Settings (media audio enabled), insert the USB receiver,
   open the app, grant mic permission, refresh, select both devices, start muted.
5. Observe actual routes and increase signal level only in a controlled bench setup.
6. Stop before unplugging or switching devices. Reconnect and start manually.

### Layout
- `android/`: Kotlin + Jetpack Compose app, DSP/route policy unit tests.
- `docs/`: build, architecture, safety, test and roadmap.
- `ios/`, `firmware/esp32/`, `hardware/`: reserved for future contributors.
- `tests/`: hardware test template.
- `.github/workflows/android.yml`: GitHub Actions build workflow (see Actions for results).

### Status
Source files and ZIP structure checked; Android SDK and Gradle were unavailable in
the authoring environment, so compilation, lint, unit-test execution, APK signing,
physical audio routing, sound exposure and latency validation remain pending.
The audio implementation is best effort: Android audio policy and headset buffering
can reroute or play already queued audio before a disconnect is detected. Do not rely
on this prototype to prevent all acoustic exposure or speaker leakage.

License: [Apache License 2.0](LICENSE).
