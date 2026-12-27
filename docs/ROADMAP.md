# Roadmap (proposed, not commitments)

## Phase 1 — Existing equipment first
- Use the Android phone's built-in microphone, Android phone, and existing
  Bluetooth bone-conduction headphones. No new microphone, USB receiver or
  custom hardware is required for this first investigation.
- Evaluate existing Android software before writing additional code.
- Record device models, Android version, actual routes, latency, connection
  stability and limitations on a controlled bench, with headphones off the head.
- Gate: establish basic technical feasibility and identify gaps. No human
  listening trial or clinical use before independent acoustic safety review.

## Phase 2 — Minimal Android development, only if needed
- Adapt the existing Kotlin/Jetpack Compose audio bridge to explicitly select
  and verify the built-in microphone and Bluetooth A2DP output.
- Preserve the muted start, digital peak cap, emergency stop, route-failure
  stop, no automatic speaker fallback, diagnostics and offline-only design.
- Gate: build + unit tests + actual device routing + measured latency +
  independent acoustic safety review.
- Current V0.1.0-alpha source is USB-only; this phase is not yet implemented.

## Phase 3 — External microphone and enhancements
- Revisit the existing USB audio bridge only if Phase 1/2 reveals a need.
- Improve routing, latency and accessible UX. Consider gain/EQ/compression
  only after output calibration. Investigate noise reduction separately.

## Future
- Public-ready Android release only after safety/accessibility/regulatory review.
- iOS: investigate native SwiftUI + AVAudioEngine and AVAudioSession routing.
- ESP32/custom hardware: consider only if existing equipment cannot meet
  measured requirements. Compare transport latency and define output limits first.
