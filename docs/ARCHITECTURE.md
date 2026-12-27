# Architecture / Design decisions

## Session state
Idle -> Checking (zero PCM and muted track) -> Listening (verified IDs, volume 0)
-> Stopping -> Stopped. Any failure ends session; manual restart only.

MainActivity handles permission, device enumeration, user controls and screen lifecycle.
AudioBridge owns one audio worker and an AudioFocusRequest, requests USB and A2DP
devices as preferred routes, checks actual IDs after starting both streams, and
monitors changes via device callbacks, routing listeners and periodic queries.
PcmSafety performs bounded attenuation, sample ramp and mono-to-stereo conversion.
Control updates are shared through volatile/atomic state; stream release occurs on
the worker. Nonblocking reads/writes avoid indefinite application-side I/O waits.
The worker refuses to unmute if the session has been cancelled.

A2DP output and USB input are deliberately required in this version. Android Audio
Policy controls physical routing. setPreferredDevice is a request, not a guarantee.
Actual route can be unknown or wrong; the prototype stops rather than intentionally
falling back to speaker or handset microphone. API 26–35 routedDevice may not report
all simultaneous routes. There is an unavoidable race under asynchronous rerouting,
and queued samples can escape even after mute/flush. Test this rigorously.

## DSP
48 kHz / signed PCM16, blocks of 480 mono samples, stereo duplicated output.
Buffer sizes at least platform minimum and four blocks. Device/codec/framework may
add more buffering and resampling. Nonblocking writes retain the unwritten portion.
Signal slider maps to 0–0.25 amplitude; hard clamp to +/-6553 sample units (~0.2 FS).
This is attenuation, not amplification or a clinically fitted limiter. Linear ramp
uses a fixed step of 1/(0.25*sampleRate); full target ramp is about 62.5 ms.
Stop is separate from a ramp and requests track mute immediately, then pause/flush.
Android media and headset volume remain independent.

## Not implemented
EQ, amplification above unity, dynamic compression, noise suppression, latency
measurement, acoustic calibration, reconnect, background service, recording,
Bluetooth pairing, BLE Audio, HFP, medical fitting, iOS, ESP32.
No patient data; logs displayed locally only. IDs are session-local; no persistence.
