package com.example.pipboylauncher

import android.Manifest
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.SoundPool
import android.net.Uri
import android.os.BatteryManager
import android.os.Bundle
import android.os.Environment
import android.provider.MediaStore
import android.telephony.PhoneStateListener
import android.telephony.SignalStrength
import android.telephony.TelephonyManager
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import java.io.File
import java.text.SimpleDateFormat
import java.util.*

class MainActivity : ComponentActivity() {

    private lateinit var soundPool: SoundPool
    private var clickSoundId = 0
    private var staticSoundId = 0

    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { /* handled at runtime */ }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val audioAttributes = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_MEDIA)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        soundPool = SoundPool.Builder()
            .setMaxStreams(2)
            .setAudioAttributes(audioAttributes)
            .build()

        try {
            clickSoundId = soundPool.load(this, R.raw.click, 1)
            staticSoundId = soundPool.load(this, R.raw.static_noise, 1)
        } catch (_: Exception) {
            // Sound files optional
        }

        requestPermissionLauncher.launch(
            arrayOf(
                Manifest.permission.READ_EXTERNAL_STORAGE,
                Manifest.permission.WRITE_EXTERNAL_STORAGE,
                Manifest.permission.READ_PHONE_STATE
            )
        )

        setContent {
            PipBoyApp(
                playClick = { if (clickSoundId != 0) soundPool.play(clickSoundId, 0.6f, 0.6f, 1, 0, 1f) },
                playStatic = { if (staticSoundId != 0) soundPool.play(staticSoundId, 0.3f, 0.3f, 1, 0, 1f) }
            )
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        soundPool.release()
    }
}

@Composable
fun PipBoyApp(playClick: () -> Unit, playStatic: () -> Unit) {
    var currentTab by remember { mutableStateOf("STAT") }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .drawBehind {
                val spacing = 3f
                for (y in 0..size.height.toInt() step spacing.toInt()) {
                    drawLine(
                        color = Color(0xFF002200).copy(alpha = 0.4f),
                        start = Offset(0f, y.toFloat()),
                        end = Offset(size.width, y.toFloat()),
                        strokeWidth = 1f
                    )
                }
            }
    ) {
        Column(modifier = Modifier.fillMaxSize().padding(12.dp)) {
            StatusBar()
            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(2.dp, Color(0xFF00FF00), RoundedCornerShape(4.dp)),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                listOf("STAT", "INV", "DATA", "MAP", "RADIO").forEach { tab ->
                    val selected = currentTab == tab
                    Text(
                        text = tab,
                        color = if (selected) Color(0xFF00FF00) else Color(0xFF006600),
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        modifier = Modifier
                            .clickable {
                                playClick()
                                currentTab = tab
                            }
                            .padding(vertical = 10.dp, horizontal = 8.dp),
                        style = if (selected) glowStyle() else TextStyle.Default
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            when (currentTab) {
                "STAT" -> StatScreen(playClick)
                "INV" -> InvScreen(playClick)
                "DATA" -> DataScreen(playClick)
                "MAP" -> MapScreen()
                "RADIO" -> RadioScreen(playStatic)
            }
        }
    }
}

@Composable
fun StatusBar() {
    val context = LocalContext.current
    var batteryPct by remember { mutableStateOf(0) }
    var isCharging by remember { mutableStateOf(false) }
    var signalLevel by remember { mutableStateOf(0) }
    var time by remember { mutableStateOf(getCurrentTime()) }

    DisposableEffect(Unit) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(c: Context?, intent: Intent?) {
                val level = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
                val scale = intent?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
                if (level != -1 && scale != -1) {
                    batteryPct = (level * 100 / scale.toFloat()).toInt()
                }
                val status = intent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
                isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
                        status == BatteryManager.BATTERY_STATUS_FULL
            }
        }
        context.registerReceiver(receiver, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        onDispose { context.unregisterReceiver(receiver) }
    }

    LaunchedEffect(Unit) {
        val tm = context.getSystemService(Context.TELEPHONY_SERVICE) as TelephonyManager
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.READ_PHONE_STATE)
            == PackageManager.PERMISSION_GRANTED
        ) {
            tm.listen(object : PhoneStateListener() {
                override fun onSignalStrengthsChanged(signalStrength: SignalStrength?) {
                    signalLevel = signalStrength?.level ?: 0
                }
            }, PhoneStateListener.LISTEN_SIGNAL_STRENGTHS)
        }
    }

    LaunchedEffect(Unit) {
        while (true) {
            time = getCurrentTime()
            kotlinx.coroutines.delay(1000)
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .border(2.dp, Color(0xFF00FF00), RoundedCornerShape(4.dp))
            .padding(8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "VAULT-TEC OS",
            color = Color(0xFF00FF00),
            fontSize = 13.sp,
            fontFamily = FontFamily.Monospace,
            style = glowStyle()
        )
        Text(
            text = "BAT $batteryPct%${if (isCharging) "+" else ""}",
            color = Color(0xFF00FF00),
            fontSize = 13.sp,
            fontFamily = FontFamily.Monospace
        )
        Text(
            text = "SIG ${"▮".repeat(signalLevel)}${"▯".repeat(4 - signalLevel)}",
            color = Color(0xFF00FF00),
            fontSize = 13.sp,
            fontFamily = FontFamily.Monospace
        )
        Text(
            text = time,
            color = Color(0xFF00FF00),
            fontSize = 13.sp,
            fontFamily = FontFamily.Monospace,
            style = glowStyle()
        )
    }
}

@Composable
fun StatScreen(playClick: () -> Unit) {
    val context = LocalContext.current

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            text = "MAIN FUNCTIONS",
            color = Color(0xFF00FF00),
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace,
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.Center,
            style = glowStyle()
        )

        PipBoyButton("TEXT / MESSAGES") {
            playClick()
            try {
                context.startActivity(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_APP_MESSAGING))
            } catch (e: Exception) {
                Toast.makeText(context, "No messaging app found", Toast.LENGTH_SHORT).show()
            }
        }
        PipBoyButton("PHONE / DIALER") {
            playClick()
            context.startActivity(Intent(Intent.ACTION_DIAL))
        }
        PipBoyButton("IMAGES / GALLERY") {
            playClick()
            context.startActivity(Intent(Intent.ACTION_VIEW, MediaStore.Images.Media.EXTERNAL_CONTENT_URI))
        }
        PipBoyButton("GOOGLE PLAY") {
            playClick()
            try {
                context.startActivity(
                    Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=com.android.vending"))
                        .setPackage("com.android.vending")
                )
            } catch (e: Exception) {
                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com")))
            }
        }
        PipBoyButton("CHROME / BROWSER") {
            playClick()
            try {
                context.startActivity(
                    Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com"))
                        .setPackage("com.android.chrome")
                )
            } catch (e: Exception) {
                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com")))
            }
        }
    }
}

@Composable
fun InvScreen(playClick: () -> Unit) {
    Column {
        Text(
            text = "INVENTORY // QUICK ACCESS",
            color = Color(0xFF00FF00),
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace,
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.Center,
            style = glowStyle()
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = "• Camera\n• Notes\n• Calculator\n• Settings\n\n(Expand this list with your own shortcuts)",
            color = Color(0xFF00AA00),
            fontSize = 16.sp,
            fontFamily = FontFamily.Monospace,
            lineHeight = 28.sp
        )
    }
}

@Composable
fun DataScreen(playClick: () -> Unit) {
    val context = LocalContext.current
    var currentPath by remember { mutableStateOf(Environment.getExternalStorageDirectory().absolutePath) }
    val files = remember(currentPath) {
        File(currentPath).listFiles()?.sortedWith(compareBy({ !it.isDirectory }, { it.name.lowercase() })) ?: emptyList()
    }

    Column {
        Text(
            text = "DATA // FILE BROWSER",
            color = Color(0xFF00FF00),
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace,
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.Center,
            style = glowStyle()
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = currentPath,
            color = Color(0xFF00AA00),
            fontSize = 12.sp,
            fontFamily = FontFamily.Monospace,
            maxLines = 2
        )
        Spacer(modifier = Modifier.height(8.dp))

        if (currentPath != Environment.getExternalStorageDirectory().absolutePath) {
            PipBoyButton(".. [UP]") {
                playClick()
                currentPath = File(currentPath).parent ?: currentPath
            }
            Spacer(modifier = Modifier.height(8.dp))
        }

        LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            items(files) { file ->
                val label = if (file.isDirectory) "[DIR] ${file.name}" else file.name
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, Color(0xFF00AA00), RoundedCornerShape(4.dp))
                        .background(Color(0xFF001100))
                        .clickable {
                            playClick()
                            if (file.isDirectory) {
                                currentPath = file.absolutePath
                            } else {
                                try {
                                    val intent = Intent(Intent.ACTION_VIEW).apply {
                                        setDataAndType(Uri.fromFile(file), getMimeType(file.name))
                                        flags = Intent.FLAG_ACTIVITY_NEW_TASK
                                    }
                                    context.startActivity(intent)
                                } catch (e: Exception) {
                                    Toast.makeText(context, "Cannot open this file type", Toast.LENGTH_SHORT).show()
                                }
                            }
                        }
                        .padding(12.dp)
                ) {
                    Text(
                        text = label,
                        color = Color(0xFF00FF00),
                        fontSize = 14.sp,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }
        }
    }
}

@Composable
fun MapScreen() {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = "MAP // LOCAL AREA",
            color = Color(0xFF00FF00),
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace,
            style = glowStyle()
        )
        Spacer(modifier = Modifier.height(24.dp))
        Text(
            text = "┌─────────────────────┐\n" +
                    "│                     │\n" +
                    "│    [ YOU ARE HERE ] │\n" +
                    "│          ▲          │\n" +
                    "│                     │\n" +
                    "└─────────────────────┘",
            color = Color(0xFF00AA00),
            fontSize = 16.sp,
            fontFamily = FontFamily.Monospace,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = "Location services can be wired in later\nfor a real map view.",
            color = Color(0xFF006600),
            fontSize = 13.sp,
            fontFamily = FontFamily.Monospace,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
fun RadioScreen(playStatic: () -> Unit) {
    var playing by remember { mutableStateOf(false) }

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = "RADIO // DIAMOND CITY RADIO",
            color = Color(0xFF00FF00),
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace,
            style = glowStyle()
        )
        Spacer(modifier = Modifier.height(24.dp))
        Text(
            text = if (playing) "► NOW PLAYING" else "■ STOPPED",
            color = Color(0xFF00FF00),
            fontSize = 20.sp,
            fontFamily = FontFamily.Monospace
        )
        Spacer(modifier = Modifier.height(16.dp))
        PipBoyButton(if (playing) "STOP TRANSMISSION" else "START TRANSMISSION") {
            playing = !playing
            if (playing) playStatic()
        }
        Spacer(modifier = Modifier.height(24.dp))
        Text(
            text = "Add your own radio streams or local audio files later.",
            color = Color(0xFF006600),
            fontSize = 13.sp,
            fontFamily = FontFamily.Monospace,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
fun PipBoyButton(label: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp)
            .border(2.dp, Color(0xFF00FF00), RoundedCornerShape(6.dp))
            .background(Color(0xFF001A00))
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = Color(0xFF00FF00),
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace,
            style = glowStyle()
        )
    }
}

fun glowStyle() = TextStyle(
    shadow = Shadow(
        color = Color(0xFF00FF00),
        offset = Offset(0f, 0f),
        blurRadius = 10f
    )
)

fun getCurrentTime(): String =
    SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date())

fun getMimeType(name: String): String {
    return when {
        name.endsWith(".jpg", true) || name.endsWith(".jpeg", true) -> "image/jpeg"
        name.endsWith(".png", true) -> "image/png"
        name.endsWith(".pdf", true) -> "application/pdf"
        name.endsWith(".txt", true) -> "text/plain"
        name.endsWith(".mp3", true) -> "audio/mpeg"
        name.endsWith(".mp4", true) -> "video/mp4"
        else -> "*/*"
    }
}
