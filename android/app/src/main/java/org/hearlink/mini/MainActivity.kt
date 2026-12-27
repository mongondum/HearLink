package org.hearlink.mini

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

class MainActivity : ComponentActivity() {
    private lateinit var bridge: AudioBridge
    private var status by mutableStateOf(BridgeState())
    private var inputs by mutableStateOf(emptyList<Device>())
    private var outputs by mutableStateOf(emptyList<Device>())
    private var inputId by mutableStateOf<Int?>(null)
    private var outputId by mutableStateOf<Int?>(null)
    private var volume by mutableIntStateOf(0)
    private var permission by mutableStateOf(false)
    private val microphonePermission = registerForActivityResult(ActivityResultContracts.RequestPermission()) {
        permission = it
        if (!it) status = BridgeState("Blocked", "Microphone permission denied. Use Settings to grant it.")
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        permission = checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        bridge = AudioBridge(this, { state ->
            status = state
            if (!state.busy) {
                volume = 0
                window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            }
        }, { refreshDevices() })
        refreshDevices()
        setContent {
            MaterialTheme(colorScheme = lightColorScheme(
                primary = Color(0xFF006B60), onPrimary = Color.White,
                secondary = Color(0xFF40635E), surface = Color(0xFFF5F9F8)
            )) {
                Surface(Modifier.fillMaxSize()) { Screen() }
            }
        }
    }

    private fun refreshDevices() {
        inputs = bridge.availableInputs()
        outputs = bridge.availableOutputs()
        if (inputs.none { it.id == inputId }) inputId = null
        if (outputs.none { it.id == outputId }) outputId = null
    }

    override fun onResume() {
        super.onResume()
        permission = checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        if (::bridge.isInitialized) refreshDevices()
    }
    override fun onPause() {
        if (::bridge.isInitialized) bridge.stop("App left foreground. Restart manually.")
        super.onPause()
    }
    override fun onDestroy() {
        if (::bridge.isInitialized) bridge.close()
        super.onDestroy()
    }

    @Composable
    private fun Screen() {
        Column(
            Modifier.fillMaxSize().safeDrawingPadding().verticalScroll(rememberScrollState()).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text("HearLink Mini", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold)
            Text("V0.1 • USB → Bluetooth Audio Bridge", color = MaterialTheme.colorScheme.secondary)
            Text("Experimental / ต้นแบบทดลอง • ไม่ใช่เครื่องช่วยฟังทางการแพทย์",
                style = MaterialTheme.typography.bodyMedium)
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("อุปกรณ์ / Devices", style = MaterialTheme.typography.titleLarge)
                    DevicePicker("ไมค์ USB / USB input", inputs, inputId, !status.busy) { inputId = it }
                    DevicePicker("หูฟัง A2DP / Bluetooth output", outputs, outputId, !status.busy) { outputId = it }
                    OutlinedButton(onClick = { refreshDevices() }, enabled = !status.busy) {
                        Text("ค้นหาใหม่ / Refresh")
                    }
                    if (!permission) {
                        Button(onClick = { microphonePermission.launch(Manifest.permission.RECORD_AUDIO) }) {
                            Text("อนุญาตไมค์ / Grant microphone access")
                        }
                    }
                }
            }
            Text("ก่อนเริ่ม: ถอดหูฟังออกจากศีรษะ ลดเสียง Media ของมือถือ และทดสอบบนโต๊ะก่อน",
                style = MaterialTheme.typography.bodyLarge)
            if (status.busy) {
                Button(onClick = { volume = 0; bridge.stop() },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 64.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFAE2727))) {
                    Text("หยุดเสียง / STOP", fontSize = 22.sp)
                }
            } else {
                Button(
                    enabled = permission && inputId != null && outputId != null,
                    onClick = {
                        val i = inputId
                        val o = outputId
                        if (i != null && o != null) {
                            volume = 0
                            window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                            bridge.start(i, o)
                        }
                    },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 64.dp)
                ) { Text("เริ่มแบบเงียบ / START MUTED", fontSize = 20.sp) }
            }
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) {
                    Text("ระดับสัญญาณ / Signal level", style = MaterialTheme.typography.titleMedium)
                    Text("$volume%", style = MaterialTheme.typography.headlineMedium)
                    Slider(value = volume.toFloat(), onValueChange = {
                        volume = it.toInt()
                        bridge.setVolume(volume)
                    }, valueRange = 0f..100f, enabled = status.phase == "Listening")
                    Text("0–100% คือสัดส่วนของเพดานดิจิทัลภายในแอป ไม่ใช่ระดับ dB SPL ที่หู")
                    OutlinedButton(onClick = { volume = 0; bridge.stop("Emergency mute / stop.") },
                        enabled = status.busy, modifier = Modifier.fillMaxWidth()) {
                        Text("ตัดเสียงฉุกเฉิน / Emergency stop")
                    }
                }
            }
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    Text("ตรวจสอบเส้นทาง / Diagnostics", style = MaterialTheme.typography.titleLarge)
                    Text(status.phase, fontWeight = FontWeight.Bold)
                    Text(status.message)
                    HorizontalDivider()
                    Text("Actual input: ${status.input}")
                    Text("Actual output: ${status.output}")
                    Text("Frames submitted: ${status.frames}")
                    Text("Output underruns: ${status.underruns}")
                    Text("Format: 48 kHz, PCM16, mono → stereo")
                    Text("Frames/underruns are not end-to-end latency.", style = MaterialTheme.typography.bodySmall)
                }
            }
            Text("No recording • No network • No ads\nForeground only. Returns to mute every session.",
                color = MaterialTheme.colorScheme.secondary)
            Text("เพดานสัญญาณดิจิทัลและการตรวจเส้นทางไม่รับประกันความปลอดภัยของเสียงจริง หรือป้องกันเสียงรั่วสู่ลำโพงได้ทุกกรณี",
                style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun DevicePicker(label: String, items: List<Device>, selected: Int?, enabled: Boolean,
                         onSelect: (Int) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Column {
        Text(label, fontWeight = FontWeight.Medium)
        Box {
            OutlinedButton(onClick = { expanded = true }, enabled = enabled && items.isNotEmpty(),
                modifier = Modifier.fillMaxWidth()) {
                Text(items.firstOrNull { it.id == selected }?.label
                    ?: if (items.isEmpty()) "ไม่พบอุปกรณ์ / Not found" else "เลือกอุปกรณ์ / Select")
            }
            DropdownMenu(expanded = expanded && enabled, onDismissRequest = { expanded = false }) {
                items.forEach { device ->
                    DropdownMenuItem(text = { Text(device.label) }, onClick = {
                        expanded = false
                        onSelect(device.id)
                    })
                }
            }
        }
    }
}
