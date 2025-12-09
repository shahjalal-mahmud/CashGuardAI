package com.teamdrishty.cashguard.ui.screens

import android.util.Log
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.navigation.NavController
import com.google.gson.Gson
import com.teamdrishty.cashguard.utils.CameraXManager
import com.teamdrishty.cashguard.utils.ClassificationResult
import com.teamdrishty.cashguard.utils.RequestCameraPermission
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScanScreen(navController: NavController, denomination: String? = "200") {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var hasCameraPermission by remember { mutableStateOf(false) }
    var isAnalyzing by remember { mutableStateOf(false) }

    // Get denomination from navigation or default to 200
    val selectedDenomination = remember { mutableStateOf(denomination ?: "200") }

    val cameraManager = remember { CameraXManager(context) }
    val coroutineScope = rememberCoroutineScope()

    // Set denomination when screen is created or denomination changes
    LaunchedEffect(selectedDenomination.value) {
        cameraManager.setDenomination(selectedDenomination.value)
    }

    // Clean up on exit
    DisposableEffect(Unit) {
        onDispose {
            // Camera cleanup will be handled when navigating away
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Scan ${selectedDenomination.value} Taka Note",
                        style = MaterialTheme.typography.titleLarge
                    )
                },
                navigationIcon = {
                    IconButton(onClick = {
                        navController.popBackStack()
                    }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    // Denomination selection radio buttons
                    Row(
                        modifier = Modifier
                            .padding(end = 16.dp)
                            .selectableGroup(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        DenominationRadioButton(
                            value = "200",
                            selectedValue = selectedDenomination.value,
                            onValueSelected = {
                                selectedDenomination.value = it
                                cameraManager.setDenomination(it)
                            }
                        )
                        DenominationRadioButton(
                            value = "500",
                            selectedValue = selectedDenomination.value,
                            onValueSelected = {
                                selectedDenomination.value = it
                                cameraManager.setDenomination(it)
                            }
                        )
                    }
                }
            )
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            if (!hasCameraPermission) {
                RequestCameraPermission(
                    onPermissionGranted = { hasCameraPermission = true },
                    onPermissionDenied = { navController.popBackStack() }
                )

                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text("Requesting camera permission...")
                    CircularProgressIndicator()
                }
            } else {
                AndroidView(
                    factory = { context ->
                        PreviewView(context).apply {
                            scaleType = PreviewView.ScaleType.FILL_CENTER

                            cameraManager.startCamera(
                                previewView = this,
                                lifecycleOwner = lifecycleOwner,
                                coroutineScope = coroutineScope
                            ) { result: ClassificationResult ->
                                if (!isAnalyzing) {
                                    isAnalyzing = true

                                    coroutineScope.launch(Dispatchers.Main) {
                                        try {
                                            // Show analyzing state
                                            delay(2000L)

                                            // Serialize the ClassificationResult to JSON
                                            val resultJson = Gson().toJson(result)
                                            // Navigate with JSON string
                                            navController.navigate("result/$resultJson")
                                        } catch (e: Exception) {
                                            Log.e("ScanScreen", "Navigation failed", e)
                                        } finally {
                                            isAnalyzing = false
                                        }
                                    }
                                }
                            }
                        }
                    },
                    modifier = Modifier.fillMaxSize()
                )

                // Overlay for scanning instructions
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.BottomCenter
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier.padding(bottom = 50.dp)
                    ) {
                        if (isAnalyzing) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                CircularProgressIndicator()
                                Text(
                                    "Analyzing ${selectedDenomination.value} Taka note...",
                                    modifier = Modifier.padding(top = 8.dp)
                                )
                                Text(
                                    "Please wait",
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.padding(top = 4.dp)
                                )
                            }
                        } else {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    "Point camera at ${selectedDenomination.value} Taka note",
                                    textAlign = TextAlign.Center,
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    "Hold steady for automatic detection\n" +
                                            "Ensure good lighting and clear view\n" +
                                            "Fill the frame with the banknote",
                                    textAlign = TextAlign.Center,
                                    style = MaterialTheme.typography.bodySmall
                                )
                                Spacer(modifier = Modifier.height(16.dp))

                                Button(
                                    onClick = {
                                        isAnalyzing = true
                                        coroutineScope.launch {
                                            delay(3000L) // Simulate analysis
                                            // For now, just show it's working
                                            isAnalyzing = false
                                        }
                                    },
                                    enabled = !isAnalyzing
                                ) {
                                    Text("Force Check Current Frame")
                                }
                            }
                        }
                    }
                }

                // Scanning frame overlay
                if (!isAnalyzing) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(50.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val width = size.width
                            val height = size.height
                            val frameWidth = width * 0.8f
                            val frameHeight = frameWidth * 0.5f // Banknote aspect ratio

                            drawRect(
                                color = Color.Green.copy(alpha = 0.3f),
                                topLeft = Offset((width - frameWidth) / 2, (height - frameHeight) / 2),
                                size = Size(frameWidth, frameHeight),
                                style = Stroke(width = 4f)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DenominationRadioButton(
    value: String,
    selectedValue: String,
    onValueSelected: (String) -> Unit
) {
    val isSelected = value == selectedValue

    Row(
        modifier = Modifier
            .selectable(
                selected = isSelected,
                onClick = { onValueSelected(value) },
                role = Role.RadioButton
            )
            .padding(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RadioButton(
            selected = isSelected,
            onClick = null // null because click is handled by the parent Row
        )
        Text(
            text = "${value} Taka",
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(start = 4.dp)
        )
    }
}

@Composable
fun rememberCoroutineScope(): CoroutineScope {
    return remember {
        CoroutineScope(Dispatchers.Main + Job())
    }
}