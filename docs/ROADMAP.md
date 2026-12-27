# Roadmap (proposed, not commitments)
- V0.1: buildable Android audio bridge, device-routing diagnostics, bench measurements.
  Gate: build + tests + physical routing + measured latency + independent safety review.
- V0.2: improve routing/latency and accessible UX. Consider measured gain/EQ/compression
  only after output calibration. Investigate noise reduction in a separate branch.
- V1.0: public-ready Android release only after safety/accessibility/regulatory review.
- iOS: native SwiftUI + AVAudioEngine, AVAudioSession USB/Bluetooth route feasibility.
- Hardware: ESP32 standalone remote mic, compare A2DP delay vs dedicated low-latency
  transport; original ESP32 supports Classic Bluetooth, S3/C3 do not provide Classic A2DP.
  Prototype only after setting measurable latency and output limits.
