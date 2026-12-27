package org.hearlink.mini

import android.annotation.SuppressLint
import android.content.Context
import android.media.AudioAttributes
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioFocusRequest
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioRecord
import android.media.AudioRouting
import android.media.AudioTrack
import android.media.MediaRecorder
import android.os.Handler
import android.os.Looper
import android.os.Process
import android.os.SystemClock
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.max

internal data class Device(val id: Int, val name: String, val type: Int) {
    val label: String get() = "$name (ID $id, type $type)"
}
internal data class BridgeState(
    val phase: String = "Idle",
    val message: String = "Connect USB microphone and Bluetooth media headphones.",
    val input: String = "—",
    val output: String = "—",
    val frames: Long = 0,
    val underruns: Int = 0,
    val busy: Boolean = false
)

/** Foreground-only, one worker per session. Audio objects released on worker. */
internal class AudioBridge(context: Context, private val publish: (BridgeState) -> Unit,
                           private val devicesChanged: () -> Unit) {
    private val manager = requireNotNull(context.getSystemService(AudioManager::class.java))
    private val main = Handler(Looper.getMainLooper())
    private var session: Session? = null // main thread only
    private var closed = false
    private val callback = object : AudioDeviceCallback() {
        override fun onAudioDevicesAdded(addedDevices: Array<out AudioDeviceInfo>) {
            if (!closed) devicesChanged()
        }
        override fun onAudioDevicesRemoved(removedDevices: Array<out AudioDeviceInfo>) {
            session?.let { s ->
                if (removedDevices.any { it.id == s.inputId || it.id == s.outputId }) {
                    stop("Selected device disconnected. Reconnect and start manually.")
                }
            }
            if (!closed) devicesChanged()
        }
    }
    init { manager.registerAudioDeviceCallback(callback, main) }

    private fun inputs() = manager.getDevices(AudioManager.GET_DEVICES_INPUTS)
        .filter { it.isSource && (it.type == AudioDeviceInfo.TYPE_USB_DEVICE ||
            it.type == AudioDeviceInfo.TYPE_USB_HEADSET) }
    private fun outputs() = manager.getDevices(AudioManager.GET_DEVICES_OUTPUTS)
        .filter { it.isSink && it.type == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP }
    private fun AudioDeviceInfo.describe() = Device(id, productName.toString(), type)
    fun availableInputs() = inputs().map { it.describe() }
    fun availableOutputs() = outputs().map { it.describe() }

    fun start(inputId: Int, outputId: Int) {
        if (session != null || closed) return
        val input = inputs().firstOrNull { it.id == inputId }
        val output = outputs().firstOrNull { it.id == outputId }
        if (input == null || output == null || manager.mode != AudioManager.MODE_NORMAL) {
            publish(BridgeState("Blocked", "Select connected USB and A2DP devices; end active calls."))
            return
        }
        val s = Session(inputId, outputId)
        session = s
        publish(BridgeState("Checking", "Starting muted; verifying actual routes…", busy = true))
        Thread({ run(s, input, output) }, "HearLinkAudio").start()
    }

    fun setVolume(value: Int) { session?.percent = value.coerceIn(0, 100) }
    fun stop(reason: String = "Stopped by user.") {
        session?.let {
            it.abort(reason)
            if (!closed) publish(BridgeState("Stopping", reason, busy = true))
        }
    }
    fun close() {
        closed = true
        stop("Activity closed.")
        manager.unregisterAudioDeviceCallback(callback)
    }

    private class Session(val inputId: Int, val outputId: Int) {
        val stopped = AtomicBoolean(false)
        @Volatile var percent = 0
        @Volatile var reason = "Stopped."
        private val gate = Any()
        private var track: AudioTrack? = null
        fun attach(t: AudioTrack) = synchronized(gate) {
            check(t.setVolume(0f) == AudioTrack.SUCCESS) { "Initial output mute failed." }
            track = t
        }
        fun unmute(): Boolean = synchronized(gate) {
            !stopped.get() && track?.setVolume(1f) == AudioTrack.SUCCESS
        }
        fun abort(why: String) = synchronized(gate) {
            if (stopped.compareAndSet(false, true)) reason = why
            runCatching { track?.setVolume(0f) }
            Unit
        }
        fun detach() = synchronized(gate) { track = null }
    }

    private fun post(s: Session, state: BridgeState) {
        main.post { if (!closed && session === s && !s.stopped.get()) publish(state) }
    }

    @SuppressLint("MissingPermission") // permission checked by Activity, failures handled here
    private fun run(s: Session, input: AudioDeviceInfo, output: AudioDeviceInfo) {
        var record: AudioRecord? = null
        var track: AudioTrack? = null
        var focus: AudioFocusRequest? = null
        var routing: AudioRouting.OnRoutingChangedListener? = null
        var finalInput = "—"
        var finalOutput = "—"
        var frames = 0L
        var underruns = 0
        var result = "Stopped."
        try {
            Process.setThreadPriority(Process.THREAD_PRIORITY_AUDIO)
            val rate = 48000
            val block = 480 // 10 ms input; not end-to-end latency
            val attributes = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build()
            val request = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
                .setAudioAttributes(attributes)
                .setWillPauseWhenDucked(true)
                .setOnAudioFocusChangeListener({ change ->
                    if (change != AudioManager.AUDIOFOCUS_GAIN) s.abort("Audio focus lost. Restart manually.")
                }, main).build()
            focus = request
            check(manager.requestAudioFocus(request) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED) {
                "Audio focus unavailable."
            }
            val inMin = AudioRecord.getMinBufferSize(rate, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT)
            val outMin = AudioTrack.getMinBufferSize(rate, AudioFormat.CHANNEL_OUT_STEREO, AudioFormat.ENCODING_PCM_16BIT)
            check(inMin > 0 && outMin > 0) { "48 kHz PCM unsupported." }
            val r = AudioRecord.Builder()
                .setAudioSource(MediaRecorder.AudioSource.MIC)
                .setAudioFormat(AudioFormat.Builder().setSampleRate(rate)
                    .setChannelMask(AudioFormat.CHANNEL_IN_MONO)
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT).build())
                .setBufferSizeInBytes(max(inMin, block * 2 * 4)).build()
            record = r
            check(r.state == AudioRecord.STATE_INITIALIZED) { "USB input initialization failed." }
            val t = AudioTrack.Builder().setAudioAttributes(attributes)
                .setAudioFormat(AudioFormat.Builder().setSampleRate(rate)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_STEREO)
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT).build())
                .setBufferSizeInBytes(max(outMin, block * 4 * 4))
                .setTransferMode(AudioTrack.MODE_STREAM).build()
            track = t
            check(t.state == AudioTrack.STATE_INITIALIZED) { "Output initialization failed." }
            s.attach(t)
            check(r.setPreferredDevice(input)) { "USB input preference rejected." }
            check(t.setPreferredDevice(output)) { "Bluetooth output preference rejected." }
            check(!s.stopped.get()) { s.reason }
            r.startRecording()
            check(r.recordingState == AudioRecord.RECORDSTATE_RECORDING) { "Recording not started." }
            t.play()
            check(t.playState == AudioTrack.PLAYSTATE_PLAYING) { "Playback not started." }
            val mono = ShortArray(block)
            val stereo = ShortArray(block * 2)
            fun routesMatch(): Boolean {
                val a = r.routedDevice
                val b = t.routedDevice
                finalInput = a?.describe()?.label ?: "Unresolved"
                finalOutput = b?.describe()?.label ?: "Unresolved"
                return RoutePolicy.matches(s.inputId, s.outputId, a?.id, b?.id) &&
                    manager.mode == AudioManager.MODE_NORMAL
            }
            // Prime only silence; actual routes may be null before stream activity.
            val deadline = SystemClock.elapsedRealtime() + 3000
            var verified = false
            while (!s.stopped.get() && SystemClock.elapsedRealtime() < deadline) {
                val n = r.read(mono, 0, mono.size, AudioRecord.READ_NON_BLOCKING)
                check(n >= 0) { "Input read error $n" }
                val written = t.write(stereo, 0, stereo.size, AudioTrack.WRITE_NON_BLOCKING)
                check(written >= 0) { "Output write error $written" }
                if (n > 0 && written > 0 && routesMatch()) { verified = true; break }
                Thread.sleep(5)
            }
            check(verified && !s.stopped.get()) { if (s.stopped.get()) s.reason else "Actual routes not verified within 3 s." }
            val listener = AudioRouting.OnRoutingChangedListener { changed ->
                val expected = if (changed === r) s.inputId else s.outputId
                if (!s.stopped.get() && runCatching { changed.routedDevice?.id }.getOrNull() != expected) {
                    s.abort("Actual audio route changed. Restart manually.")
                }
            }
            routing = listener
            r.addOnRoutingChangedListener(listener, main)
            t.addOnRoutingChangedListener(listener, main)
            check(routesMatch() && s.unmute()) { "Route changed or session stopped before unmute." }
            val safety = PcmSafety(rate)
            var lastReport = 0L
            var lastProgress = SystemClock.elapsedRealtime()
            var pending = 0
            var offset = 0
            while (!s.stopped.get()) {
                if (!routesMatch()) { s.abort("Audio route or phone mode changed."); break }
                if (pending == 0) {
                    val n = r.read(mono, 0, mono.size, AudioRecord.READ_NON_BLOCKING)
                    check(n >= 0) { "Input read error $n" }
                    if (n > 0) {
                        safety.stereo(mono, n, stereo, s.percent)
                        pending = n * 2
                        offset = 0
                    }
                }
                if (pending > 0 && !s.stopped.get() && routesMatch()) {
                    val count = t.write(stereo, offset, pending, AudioTrack.WRITE_NON_BLOCKING)
                    check(count >= 0 && count % 2 == 0) { "Output write error or partial frame: $count" }
                    if (count > 0) {
                        pending -= count
                        offset += count
                        frames += count / 2
                        lastProgress = SystemClock.elapsedRealtime()
                    }
                }
                val now = SystemClock.elapsedRealtime()
                check(now - lastProgress < 2000) { "Audio stream stalled." }
                if (now - lastReport >= 500) {
                    underruns = t.underrunCount
                    post(s, BridgeState("Listening", "48 kHz PCM • verified routes", finalInput,
                        finalOutput, frames, underruns, true))
                    lastReport = now
                }
                Thread.sleep(2)
            }
            result = s.reason
        } catch (e: Exception) {
            result = if (s.stopped.get()) s.reason else (e.message ?: e.javaClass.simpleName)
        } finally {
            s.abort(result)
            routing?.let { l ->
                runCatching { record?.removeOnRoutingChangedListener(l) }
                runCatching { track?.removeOnRoutingChangedListener(l) }
            }
            runCatching { track?.pause() }
            runCatching { track?.flush() }
            runCatching { record?.stop() }
            s.detach()
            runCatching { track?.release() }
            runCatching { record?.release() }
            focus?.let { runCatching { manager.abandonAudioFocusRequest(it) } }
            main.post {
                if (session === s) {
                    session = null
                    if (!closed) publish(BridgeState("Stopped", s.reason, finalInput, finalOutput, frames, underruns))
                }
            }
        }
    }
}
