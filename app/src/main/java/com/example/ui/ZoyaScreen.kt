package com.example.ui

import android.content.Intent
import android.os.Build
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.unit.Dp
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.ui.draw.scale
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.ZoyaForegroundService
import com.example.live.ZoyaState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.border

import androidx.compose.foundation.BorderStroke
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.TextField
import androidx.compose.material3.OutlinedButton
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.collectAsState

import android.content.Context
import android.net.Uri
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear




fun Modifier.neumorphic(
    color: Color = Color(0xFFE0E5EC),
    cornerRadiusDp: Dp = 32.dp,
    blurRadiusDp: Dp = 10.dp,
    offsetDp: Dp = 6.dp
) = this.drawBehind {
    val lightShadowColor = Color.White
    val darkShadowColor = Color(0xFFA3B1C6)
    
    val cornerRadius = cornerRadiusDp.toPx()
    val blurRadius = blurRadiusDp.toPx()
    val offset = offsetDp.toPx()

    drawIntoCanvas { canvas ->
        val paint = Paint()
        val frameworkPaint = paint.asFrameworkPaint()

        // Draw Dark Shadow
        frameworkPaint.color = color.toArgb()
        frameworkPaint.setShadowLayer(
            blurRadius,
            offset,
            offset,
            darkShadowColor.toArgb()
        )
        canvas.drawRoundRect(
            left = 0f,
            top = 0f,
            right = size.width,
            bottom = size.height,
            radiusX = cornerRadius,
            radiusY = cornerRadius,
            paint = paint
        )

        // Draw Light Shadow
        frameworkPaint.color = color.toArgb()
        frameworkPaint.setShadowLayer(
            blurRadius,
            -offset,
            -offset,
            lightShadowColor.toArgb()
        )
        canvas.drawRoundRect(
            left = 0f,
            top = 0f,
            right = size.width,
            bottom = size.height,
            radiusX = cornerRadius,
            radiusY = cornerRadius,
            paint = paint
        )
    }
}

@Composable
fun NeumorphicButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    text: String,
    textColor: Color = Color(0xFF4A6572)
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(targetValue = if (isPressed) 0.95f else 1f, animationSpec = tween(150))

    Box(
        modifier = modifier
            .scale(scale)
            .neumorphic(cornerRadiusDp = 24.dp)
            .clickable(
                interactionSource = interactionSource,
                indication = null, // Remove default ripple for neumorphism
                onClick = onClick
            )
            .padding(horizontal = 24.dp, vertical = 14.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(text, color = textColor, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
    }
}

@Composable
fun ZoyaScreen() {
    val navController = rememberNavController()

    NavHost(navController = navController, startDestination = "home") {
        composable("home") {
            HomeScreen(
                onNavigateToChat = { navController.navigate("chat") }
            )
        }
        composable("chat") {
            ChatScreen(
                onNavigateBack = { navController.popBackStack() }
            )
        }
    }
}

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(onNavigateToChat: () -> Unit) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("TokenPrefs", Context.MODE_PRIVATE) }
    var apiKey by remember { mutableStateOf(prefs.getString("api_key", "") ?: "") }
    var showApiKeyDialog by remember { mutableStateOf(apiKey.isEmpty()) }
    var zoyaState by remember { mutableStateOf(ZoyaForegroundService.currentState) }
    var serviceStarted by remember { mutableStateOf(ZoyaForegroundService.activeService != null) }
    var showMenu by remember { mutableStateOf(false) }

    val permissionLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        if (permissions[android.Manifest.permission.RECORD_AUDIO] == true) {
            val intent = Intent(context, ZoyaForegroundService::class.java)
            ContextCompat.startForegroundService(context, intent)
            serviceStarted = true
        } else {
            android.widget.Toast.makeText(context, "Microphone permission is required!", android.widget.Toast.LENGTH_SHORT).show()
        }
    }

    LaunchedEffect(Unit) {
        ZoyaForegroundService.onStateChange = { state ->
            zoyaState = state
        }
    }

    androidx.compose.material3.Scaffold(
        topBar = {
            androidx.compose.material3.TopAppBar(
                title = { Text("T.O.K.E.N.", color = Color(0xFF4A6572), fontWeight = FontWeight.Bold, fontSize = 24.sp, letterSpacing = 2.sp) },
                colors = androidx.compose.material3.TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent
                ),
                actions = {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .neumorphic(cornerRadiusDp = 12.dp, offsetDp = 4.dp, blurRadiusDp = 6.dp)
                            .clickable { showMenu = !showMenu },
                        contentAlignment = Alignment.Center
                    ) {
                        Text("⚙", color = Color(0xFF4A6572), fontSize = 20.sp)
                    }
                    androidx.compose.material3.DropdownMenu(
                        expanded = showMenu,
                        onDismissRequest = { showMenu = false },
                        modifier = Modifier
                            .background(Color(0xFFE0E5EC))
                            .border(1.dp, Color.White, RoundedCornerShape(12.dp))
                    ) {
                        androidx.compose.material3.DropdownMenuItem(
                            text = { Text("View Logs", color = Color(0xFF4A6572)) },
                            onClick = {
                                showMenu = false
                                onNavigateToChat()
                            }
                        )
                        androidx.compose.material3.DropdownMenuItem(
                            text = { Text("API Key Settings", color = Color(0xFF4A6572)) },
                            onClick = {
                                showMenu = false
                                showApiKeyDialog = true
                            }
                        )
                        androidx.compose.material3.DropdownMenuItem(
                            text = { Text("Accessibility Settings (Auto-Click)", color = Color(0xFF4A6572)) },
                            onClick = {
                                showMenu = false
                                val intent = Intent(android.provider.Settings.ACTION_ACCESSIBILITY_SETTINGS)
                                intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK
                                context.startActivity(intent)
                            }
                        )
                    }
                }
            )
        },
        containerColor = Color.Transparent
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFFE0E5EC))
                .padding(paddingValues),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .padding(16.dp)
                    .neumorphic(cornerRadiusDp = 32.dp)
                    .padding(24.dp)
            ) {
                Spacer(modifier = Modifier.height(20.dp))
                
                ZoyaOrb(state = zoyaState)
                
                Spacer(modifier = Modifier.height(60.dp))

                if (!serviceStarted) {
                    if (apiKey.isEmpty()) {
                        NeumorphicButton(
                            text = "Setup API Key",
                            onClick = { showApiKeyDialog = true }
                        )
                    } else {
                        NeumorphicButton(
                            text = "Initialize T.O.K.E.N.",
                            onClick = {
                                val hasMic = ContextCompat.checkSelfPermission(context, android.Manifest.permission.RECORD_AUDIO) == android.content.pm.PackageManager.PERMISSION_GRANTED
                                val hasContacts = ContextCompat.checkSelfPermission(context, android.Manifest.permission.READ_CONTACTS) == android.content.pm.PackageManager.PERMISSION_GRANTED
                                val hasPhone = ContextCompat.checkSelfPermission(context, android.Manifest.permission.CALL_PHONE) == android.content.pm.PackageManager.PERMISSION_GRANTED
                                
                                if (hasMic && hasContacts && hasPhone) {
                                    val intent = Intent(context, ZoyaForegroundService::class.java)
                                    ContextCompat.startForegroundService(context, intent)
                                    serviceStarted = true
                                } else {
                                    permissionLauncher.launch(
                                        arrayOf(
                                            android.Manifest.permission.RECORD_AUDIO,
                                            android.Manifest.permission.READ_CONTACTS,
                                            android.Manifest.permission.CALL_PHONE
                                        )
                                    )
                                }
                            }
                        )
                    }
                } else if (zoyaState == ZoyaState.IDLE) {
                    NeumorphicButton(
                        text = "Reconnect Uplink",
                        onClick = {
                            val service = ZoyaForegroundService.activeService
                            if (service != null) {
                                service.reconnectSession()
                            } else {
                                val intent = Intent(context, ZoyaForegroundService::class.java)
                                ContextCompat.startForegroundService(context, intent)
                            }
                        }
                    )
                    
                    Spacer(modifier = Modifier.height(16.dp))
                    
                    NeumorphicButton(
                        text = "Terminate Session",
                        textColor = Color(0xFFE53935),
                        onClick = {
                            val intent = Intent(context, ZoyaForegroundService::class.java)
                            context.stopService(intent)
                            serviceStarted = false
                        }
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .neumorphic(cornerRadiusDp = 16.dp, offsetDp = 2.dp, blurRadiusDp = 4.dp)
                            .padding(horizontal = 24.dp, vertical = 12.dp)
                    ) {
                        Text(
                            text = when (zoyaState) {
                                ZoyaState.LISTENING -> "Awaiting Input..."
                                ZoyaState.THINKING -> "Processing Data..."
                                ZoyaState.SPEAKING -> "Transmitting..."
                                else -> ""
                            },
                            color = Color(0xFF4A6572),
                            fontWeight = FontWeight.Medium,
                            fontSize = 18.sp
                        )
                    }
                    
                    Spacer(modifier = Modifier.height(24.dp))
                    
                    NeumorphicButton(
                        text = "Disconnect",
                        textColor = Color(0xFFE53935),
                        onClick = {
                            val intent = Intent(context, ZoyaForegroundService::class.java)
                            context.stopService(intent)
                            serviceStarted = false
                        }
                    )
                }
            }
        }
    }    
    if (showApiKeyDialog) {
        var tempKey by remember { mutableStateOf(apiKey) }
        AlertDialog(
            onDismissRequest = { showApiKeyDialog = false },
            title = { Text("Gemini API Key") },
            text = {
                Column {
                    Text("Enter your Gemini API key to use T.O.K.E.N.")
                    Spacer(modifier = Modifier.height(8.dp))
                    TextField(
                        value = tempKey,
                        onValueChange = { tempKey = it },
                        placeholder = { Text("AIza...") },
                        visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation(),
                        trailingIcon = {
                            if (tempKey.isNotEmpty()) {
                                androidx.compose.material3.IconButton(onClick = { tempKey = "" }) {
                                    androidx.compose.material3.Icon(
                                        imageVector = Icons.Filled.Clear,
                                        contentDescription = "Clear text"
                                    )
                                }
                            }
                        }
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Get your API key here",
                        color = Color(0xFF00B0FF),
                        modifier = Modifier.clickable {
                            val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://aistudio.google.com/app/apikey"))
                            context.startActivity(intent)
                        }
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        prefs.edit().putString("api_key", tempKey).apply()
                        apiKey = tempKey
                        showApiKeyDialog = false
                    }
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { showApiKeyDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

}



@Composable
fun ZoyaOrb(state: ZoyaState) {
    val infiniteTransition = rememberInfiniteTransition()
    val time by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * kotlin.math.PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(2000, easing = androidx.compose.animation.core.LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "time"
    )

    val scale = remember { Animatable(1f) }
    val glow = remember { Animatable(0.5f) }
    
    LaunchedEffect(state) {
        when (state) {
            ZoyaState.IDLE -> {
                launch { scale.animateTo(1f, tween(800)) }
                launch { glow.animateTo(0.3f, tween(800)) }
            }
            ZoyaState.LISTENING -> {
                launch { scale.animateTo(1.1f, tween(400)) }
                launch { glow.animateTo(0.6f, tween(400)) }
            }
            ZoyaState.THINKING -> {
                launch { scale.animateTo(1.05f, tween(400)) }
                launch { glow.animateTo(0.8f, tween(400)) }
            }
            ZoyaState.SPEAKING -> {
                launch { scale.animateTo(1.2f, tween(200)) }
                launch { glow.animateTo(1f, tween(200)) }
            }
        }
    }

    Box(
        modifier = Modifier.size(220.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val baseRadius = size.minDimension / 4f
            val currentRadius = baseRadius * scale.value
            
            val primaryColor = when (state) {
                ZoyaState.IDLE -> Color(0xFF00BCD4)
                ZoyaState.LISTENING -> Color(0xFF7C4DFF)
                ZoyaState.THINKING -> Color(0xFFFF9800)
                ZoyaState.SPEAKING -> Color(0xFF00E676)
                else -> Color.Gray
            }
            
            // 1. Ambient Glow
            drawCircle(
                brush = androidx.compose.ui.graphics.Brush.radialGradient(
                    colors = listOf(primaryColor.copy(alpha = glow.value * 0.6f), Color.Transparent),
                    center = center,
                    radius = currentRadius * 3f
                ),
                radius = currentRadius * 3f
            )

            // 2. Central Core
            drawCircle(
                color = primaryColor.copy(alpha = 0.2f),
                radius = currentRadius * 0.8f,
                center = center
            )
            drawCircle(
                color = primaryColor,
                radius = currentRadius * 0.5f,
                center = center
            )
            drawCircle(
                color = Color.White,
                radius = currentRadius * 0.2f,
                center = center
            )

            // 3. Audio Waveform Bars
            val numBars = 60
            val angleStep = 360f / numBars
            
            for (i in 0 until numBars) {
                val angle = i * angleStep
                val rad = Math.toRadians(angle.toDouble()).toFloat()
                
                // Create a wave effect based on time and position
                val waveOffset = (time + rad * 4) // wave frequency
                val amplitude = when (state) {
                    ZoyaState.IDLE -> 0.1f
                    ZoyaState.LISTENING -> 0.3f
                    ZoyaState.THINKING -> 0.6f
                    ZoyaState.SPEAKING -> 1.0f
                    else -> 0.1f
                }
                
                // Add some chaotic variance if speaking or thinking
                val noise = if (state == ZoyaState.SPEAKING) {
                    (kotlin.math.sin((time * 8 + i * 1.5).toDouble()).toFloat() * 0.4f)
                } else if (state == ZoyaState.THINKING) {
                    (kotlin.math.cos((time * 3 + i).toDouble()).toFloat() * 0.2f)
                } else 0f

                // Base height + wave height + noise
                val barHeight = currentRadius * 0.9f + (currentRadius * amplitude * (kotlin.math.sin(waveOffset.toDouble()).toFloat() * 0.5f + 0.5f + noise))
                
                rotate(angle, center) {
                    drawLine(
                        color = primaryColor,
                        start = androidx.compose.ui.geometry.Offset(center.x, center.y - currentRadius * 0.9f),
                        end = androidx.compose.ui.geometry.Offset(center.x, center.y - barHeight),
                        strokeWidth = 4.dp.toPx(),
                        cap = androidx.compose.ui.graphics.StrokeCap.Round
                    )
                }
            }
            
            // 4. Outer Rotating Dashed Ring
            rotate(time * (180f / kotlin.math.PI.toFloat()) * 0.5f, center) {
                drawCircle(
                    color = primaryColor.copy(alpha = 0.5f),
                    radius = currentRadius * 2.2f,
                    style = Stroke(
                        width = 2.dp.toPx(),
                        pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(15f, 15f))
                    )
                )
            }
            
            // 5. Inner Counter-Rotating Ring
            rotate(-time * (180f / kotlin.math.PI.toFloat()), center) {
                drawCircle(
                    color = Color.White.copy(alpha = 0.3f),
                    radius = currentRadius * 0.85f,
                    style = Stroke(
                        width = 1.dp.toPx(),
                        pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(30f, 10f))
                    )
                )
            }
        }
    }
}

@Composable
fun ChatScreen(onNavigateBack: () -> Unit) {
    val context = LocalContext.current
    val liveSessionManager = ZoyaForegroundService.activeService?.liveSessionManager
    val messages = liveSessionManager?.messages?.collectAsState(initial = emptyList())?.value ?: emptyList()

    androidx.compose.material3.Scaffold(
        containerColor = Color(0xFFE0E5EC),
        topBar = {
            androidx.compose.foundation.layout.Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                NeumorphicButton(
                    onClick = onNavigateBack,
                    text = "Back"
                )
            }
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(16.dp)
        ) {
            Text(
                text = "State: ${ZoyaForegroundService.currentState.name}",
                color = Color(0xFF4A6572),
                fontSize = 20.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.padding(bottom = 16.dp)
            )

            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(messages) { message ->
                    Text(
                        text = message,
                        color = Color.DarkGray,
                        fontSize = 16.sp
                    )
                }
            }
            
            Spacer(modifier = Modifier.height(16.dp))

            NeumorphicButton(
                onClick = { ZoyaForegroundService.activeService?.reconnectSession() },
                text = "Reconnect"
            )
        }
    }
}
