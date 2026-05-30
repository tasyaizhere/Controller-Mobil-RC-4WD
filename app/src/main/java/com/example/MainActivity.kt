package com.example

import android.os.Bundle
import android.view.HapticFeedbackConstants
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.network.HttpCarClient
import com.example.ui.theme.MyApplicationTheme
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        // Ensure screen stays awake during RC driving sessions
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        
        enableEdgeToEdge()
        setContent {
            MyApplicationTheme {
                Scaffold(
                    modifier = Modifier.fillMaxSize()
                ) { innerPadding ->
                    RcCompactDashboard(
                        modifier = Modifier.padding(innerPadding)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RcCompactDashboard(modifier: Modifier = Modifier) {
    var ipInput by remember { mutableStateOf("192.168.10.1") }
    // User configuration state
    var activeIp by remember { mutableStateOf("192.168.10.1") }
    var carState by remember { mutableStateOf(HttpCarClient.State.IDLE) }
    
    val logList = remember { mutableStateListOf<String>() }
    val localView = LocalView.current
    val keyboardController = LocalSoftwareKeyboardController.current

    val addLog = { msg: String ->
        val timestamp = SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date())
        logList.add("[$timestamp] $msg")
        if (logList.size > 40) {
            logList.removeAt(0)
        }
    }

    val carClient = remember {
        HttpCarClient(
            onStateChanged = { state -> carState = state },
            onLogAdded = { log -> addLog(log) }
        )
    }

    // Helper to send signals
    val pushCommand = { cmd: String ->
        try {
            localView.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
        } catch (e: Exception) {
            // Ignore haptic feedback errors on unsupported virtual channels/devices
        }
        carClient.sendCommand(activeIp, cmd)
    }

    Row(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFFECEFF1)) // Sleek, modern Matte Slate industrial gray background
            .padding(16.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // LEFT PANEL: Drive movement (Maju & Mundur with manual throttle design)
        Box(
            modifier = Modifier
                .weight(0.28f)
                .fillMaxHeight()
                .padding(16.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "TRANSMISI",
                    color = Color(0xFF455A64),
                    style = TextStyle(
                        fontFamily = FontFamily.SansSerif,
                        fontWeight = FontWeight.Black,
                        fontSize = 12.sp,
                        letterSpacing = 1.sp
                    ),
                    modifier = Modifier.padding(bottom = 4.dp)
                )

                // MAJU BUTTON (Tactile 3D Throttle)
                TactileDriveButton(
                    text = "MAJU",
                    isActionDanger = false,
                    onClick = { pushCommand("forward") },
                    modifier = Modifier.size(width = 110.dp, height = 75.dp)
                )

                // CENTRAL EMERGENCY STOP BUTTON
                TactileDriveButton(
                    text = "STOP",
                    isActionDanger = true,
                    onClick = { pushCommand("stop") },
                    modifier = Modifier.size(width = 110.dp, height = 65.dp)
                )

                // MUNDUR BUTTON
                TactileDriveButton(
                    text = "MUNDUR",
                    isActionDanger = false,
                    onClick = { pushCommand("backward") },
                    modifier = Modifier.size(width = 110.dp, height = 75.dp)
                )
            }
        }

        // CENTER COLUMN: Control Terminal Panel (Title, Status, Connection setup)
        Column(
            modifier = Modifier
                .weight(0.44f)
                .fillMaxHeight(),
            verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Header Section
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFFFFFFFF), RoundedCornerShape(16.dp))
                    .border(1.5.dp, Color(0xFFCFD8DC), RoundedCornerShape(16.dp))
                    .padding(12.dp)
            ) {
                Text(
                    text = "RC CAR 4WD COCKPIT",
                    color = Color(0xFF263238),
                    style = TextStyle(
                        fontFamily = FontFamily.SansSerif,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.sp
                    )
                )
                
                Spacer(modifier = Modifier.height(4.dp))

                // Connection Status Indicator on modern neutral backgrounds
                val statusText: String
                val statusColor: Color
                val statusBg: Color
                when (carState) {
                    HttpCarClient.State.OK -> {
                        statusText = "Status: Terhubung (Ready)"
                        statusColor = Color(0xFF2E7D32)
                        statusBg = Color(0xFFE8F5E9)
                    }
                    HttpCarClient.State.ERROR -> {
                        statusText = "Status: Error (Cek WiFi)"
                        statusColor = Color(0xFFC62828)
                        statusBg = Color(0xFFFFEBEE)
                    }
                    HttpCarClient.State.IDLE -> {
                        statusText = "Status: Hubungkan ke WiFi"
                        statusColor = Color(0xFF455A64)
                        statusBg = Color(0xFFECEFF1)
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(statusBg)
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(statusColor)
                    )
                    Text(
                        text = statusText,
                        color = statusColor,
                        style = TextStyle(
                            fontFamily = FontFamily.SansSerif,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    )
                }
            }

            // IP Address Setup Controls (Elegant white and matching grey palette)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFFFFFFFF), RoundedCornerShape(16.dp))
                    .border(1.5.dp, Color(0xFFCFD8DC), RoundedCornerShape(16.dp))
                    .padding(6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = ipInput,
                    onValueChange = { ipInput = it },
                    textStyle = TextStyle(
                        color = Color(0xFF263238),
                        fontFamily = FontFamily.Monospace,
                        fontSize = 13.sp
                    ),
                    placeholder = {
                        Text("192.168.10.1", color = Color(0xFF90A4AE), fontSize = 13.sp)
                    },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color(0xFF546E7A),
                        unfocusedBorderColor = Color(0xFFCFD8DC),
                        cursorColor = Color(0xFF546E7A)
                    ),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Phone,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(onDone = {
                        try {
                            keyboardController?.hide()
                        } catch (e: Exception) {
                            // Safe ignore
                        }
                        activeIp = ipInput.trim()
                        addLog("IP updated to -> $activeIp")
                    }),
                    modifier = Modifier.weight(1f)
                )

                Button(
                    onClick = {
                        try {
                            localView.performHapticFeedback(HapticFeedbackConstants.CONFIRM)
                        } catch (e: Exception) {
                            // Safe ignore
                        }
                        try {
                            keyboardController?.hide()
                        } catch (e: Exception) {
                            // Safe ignore
                        }
                        activeIp = ipInput.trim()
                        addLog("Active target: $activeIp")
                        carClient.testConnection(activeIp)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF546E7A)
                    ),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp),
                    modifier = Modifier.height(48.dp)
                ) {
                    Text(
                        text = "SET IP",
                        color = Color.White,
                        style = TextStyle(
                            fontFamily = FontFamily.SansSerif,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                    )
                }
            }
        }

        // RIGHT PANEL: Steer turning movement (Kiri & Kanan with balanced stop button)
        Box(
            modifier = Modifier
                .weight(0.28f)
                .fillMaxHeight()
                .padding(16.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "SETIR KEMUDI",
                    color = Color(0xFF455A64),
                    style = TextStyle(
                        fontFamily = FontFamily.SansSerif,
                        fontWeight = FontWeight.Black,
                        fontSize = 12.sp,
                        letterSpacing = 1.sp
                    ),
                    modifier = Modifier.padding(bottom = 4.dp)
                )

                // Left/Right buttons in a horizontal Row
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    // KIRI BUTTON
                    TactileDriveButton(
                        text = "KIRI",
                        isActionDanger = false,
                        onClick = { pushCommand("left") },
                        modifier = Modifier.size(width = 95.dp, height = 75.dp)
                    )

                    // KANAN BUTTON
                    TactileDriveButton(
                        text = "KANAN",
                        isActionDanger = false,
                        onClick = { pushCommand("right") },
                        modifier = Modifier.size(width = 95.dp, height = 75.dp)
                    )
                }

                // Wide emergency STOP button for the right hand
                TactileDriveButton(
                    text = "STOP",
                    isActionDanger = true,
                    onClick = { pushCommand("stop") },
                    modifier = Modifier.size(width = 202.dp, height = 65.dp)
                )
            }
        }
    }
}

/**
 * Highly tactile and beautiful styled RC action button modeled after physical buttons.
 * Uses overlapping offsets to provide an authentic 3D mechanical press experience.
 */
@Composable
fun TactileDriveButton(
    text: String,
    isActionDanger: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    // Tactile button colors - modern matching neutral industrial shades (charcoal/slate vs deep orange)
    val normalColor = if (isActionDanger) Color(0xFFD84315) else Color(0xFF546E7A)
    val bottomColor = if (isActionDanger) Color(0xFFBF360C) else Color(0xFF37474F)

    // Tactile bounce scale animation
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.94f else 1.0f,
        label = "button_scale"
    )

    Box(
        modifier = modifier
            .graphicsLayer(scaleX = scale, scaleY = scale)
            .clip(RoundedCornerShape(16.dp))
            .clickable(
                interactionSource = interactionSource,
                indication = null, // Custom snappy mechanical feedback
                onClick = onClick
            ),
        contentAlignment = Alignment.BottomCenter
    ) {
        // Physical Beveled Base Lip (Provides the bottom 3D shadow/thickness)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(bottomColor, RoundedCornerShape(16.dp))
        )

        // Top cap surface that moves up and down when pressed/active
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = if (isPressed) 0.dp else 4.dp) // Expose bottom lip when unpressed
                .offset(y = if (isPressed) 4.dp else 0.dp) // Physics depression offset
                .background(normalColor, RoundedCornerShape(16.dp))
                .border(1.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(16.dp)),
            contentAlignment = Alignment.Center
        ) {
            val arrow = when (text) {
                "MAJU" -> "▲"
                "KIRI" -> "◀"
                "STOP" -> "■"
                "KANAN" -> "▶"
                "MUNDUR" -> "▼"
                else -> ""
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = arrow,
                    color = Color.White,
                    fontSize = 18.sp,
                    style = TextStyle(fontWeight = FontWeight.Bold)
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = text,
                    color = Color.White,
                    style = TextStyle(
                        fontFamily = FontFamily.SansSerif,
                        fontWeight = FontWeight.Black,
                        fontSize = 12.sp,
                        shadow = Shadow(
                            color = Color.Black.copy(alpha = 0.4f),
                            offset = Offset(0f, 1.5f),
                            blurRadius = 3f
                        )
                    ),
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}
