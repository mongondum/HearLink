# V0.1 bench test / คู่มือทดสอบ

**Status: all physical tests pending. No human-use validation.**

## Preparation
- Build and run unit tests and lint. Record commit hash, build date and tool versions.
- USB receiver must present an Android-compatible USB Audio Class input.
- Pair A2DP headset using Android Settings and enable Media audio. Turn off multipoint
  connections to other phones if possible.
- Keep transducer OFF the head, minimize phone/headset volume, use a calibrated
  measurement setup capable of measuring bone-conduction output where needed.
- Do not use patient audio or publish device serials or personally identifying logs.

## Cases (record pass/fail, observation, actual routes, dates)
| ID | Test | Expected |
|---|---|---|
| T01 | Deny microphone permission | Start disabled; no capture |
| T02 | No USB or no paired A2DP device | Start disabled; no fallback |
| T03 | Select USB and A2DP; start with headset off head | Checking muted; actual IDs match selections before Listening; volume 0 |
| T04 | Feed a low test speech signal at USB mic | Bench output corresponds to microphone when signal setting increased; no direct claim of safety |
| T05 | Raise and lower signal level | Gradual digital signal change; recorded output remains within calibrated test bounds |
| T06 | Stop at nonzero signal level | Stop requested immediately; measure residual buffered output and time to silence |
| T07 | Unplug USB while streaming | Session stops; no sustained fallback to phone mic |
| T08 | Turn off headset while streaming | Session stops; measure speaker leakage/residual audio, if any |
| T09 | Switch media route in system UI | Detect mismatch and stop; document any transient wrong-route audio |
| T10 | Home button, lock screen, call, audio focus loss | Stop, manual restart required |
| T11 | Reconnect USB and headset | Select current IDs; start at 0; no stale auto-restart |
| T12 | Repeated start/stop x20 | No stuck session / crash / resource leak |
| T13 | Run 15 min on bench | Note underruns, dropouts, thermal behavior; zero underruns is desired, not guaranteed |
| T14 | USB input with incompatible format | Explicit failure or document platform resampling; no fallback |
| T15 | Latency measurement | Record results, not an assumed number |
| T16 | Rotate screen / permission revoked in Settings | Session stops; no uncommanded resume |

A single wrong-route audible event is a safety finding, even if the app detects it.
Do not mark T06–T10 as passing simply because the UI says Stopped. Measure physical
output and stop timing. Determine acceptance criteria with engineering/audiology
before declaring human-use readiness.

## End-to-end latency
Use a repeatable short click or other test signal at the USB microphone and calibrated
measurement of the actual transducer (e.g. suitable artificial mastoid/accelerometer
with synchronized capture). Capture reference and output on the same clock.
Measure onset difference or cross-correlate signals; repeat >=20 times per device pair,
report median, max, p95, dropouts and test conditions. Account for reference-path
delay. The UI counters do not measure latency. Compare separately to a low-latency
wired reference and assess tolerability with qualified specialists after safety review.

## Compatibility matrix
Record phone model + OS, USB mic/receiver model, headset model/codec,
actual input/output IDs (redact from public report if needed), device connection
behavior, latency, dropout count and measured output conditions.
Use tests/compatibility-template.csv.
