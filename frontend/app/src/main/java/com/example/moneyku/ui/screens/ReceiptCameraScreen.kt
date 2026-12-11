package com.example.moneyku.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.view.CameraController
import androidx.camera.view.LifecycleCameraController
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.FlashOff
import androidx.compose.material.icons.outlined.FlashOn
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleOwner
import com.example.moneyku.data.ocr.ReceiptImages
import com.example.moneyku.ui.components.showToast
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val CamBackground = Color(0xFF051424)
private val CamGreen = Color(0xFF10B981)
private val CamGlow = Color(0xFF34D399)
private val CamOverlay = Color(0x99010F1F)

@Composable
internal fun ReceiptCameraStep(
    isScanning: Boolean,
    onClose: () -> Unit,
    onCaptured: (Bitmap) -> Unit,
    onManual: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var hasPermission by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED)
    }
    var isFlashOn by remember { mutableStateOf(false) }
    var isCapturing by remember { mutableStateOf(false) }
    val busy = isScanning || isCapturing

    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        hasPermission = granted
        if (!granted) showToast(context, "Camera permission is needed to scan receipts")
    }
    val galleryLauncher = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            isCapturing = true
            scope.launch {
                val bitmap = withContext(Dispatchers.IO) {
                    try {
                        ReceiptImages.fromUri(context, uri)
                    } catch (e: Exception) {
                        null
                    }
                }
                isCapturing = false
                if (bitmap != null) onCaptured(bitmap) else showToast(context, "Couldn't open that image")
            }
        }
    }

    LaunchedEffect(Unit) {
        if (!hasPermission) permissionLauncher.launch(Manifest.permission.CAMERA)
    }

    val lifecycleOwner = context as? LifecycleOwner
    val cameraController = remember {
        LifecycleCameraController(context).apply { setEnabledUseCases(CameraController.IMAGE_CAPTURE) }
    }
    if (hasPermission && lifecycleOwner != null) {
        DisposableEffect(lifecycleOwner) {
            cameraController.bindToLifecycle(lifecycleOwner)
            onDispose { cameraController.unbind() }
        }
    }
    LaunchedEffect(isFlashOn, hasPermission) {
        if (hasPermission) cameraController.enableTorch(isFlashOn)
    }

    fun capture() {
        if (busy) return
        if (!hasPermission) {
            permissionLauncher.launch(Manifest.permission.CAMERA)
            return
        }
        isCapturing = true
        cameraController.takePicture(
            ContextCompat.getMainExecutor(context),
            object : ImageCapture.OnImageCapturedCallback() {
                override fun onCaptureSuccess(image: ImageProxy) {
                    val rotation = image.imageInfo.rotationDegrees
                    val raw = try {
                        image.toBitmap()
                    } finally {
                        image.close()
                    }
                    scope.launch {
                        val bitmap = withContext(Dispatchers.Default) { ReceiptImages.prepare(raw, rotation) }
                        isCapturing = false
                        onCaptured(bitmap)
                    }
                }

                override fun onError(exception: ImageCaptureException) {
                    isCapturing = false
                    showToast(context, "Couldn't take the photo. Please try again.")
                }
            }
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(CamBackground)
    ) {
        if (hasPermission) {
            AndroidView(
                factory = { viewContext ->
                    PreviewView(viewContext).apply {
                        scaleType = PreviewView.ScaleType.FILL_CENTER
                        controller = cameraController
                    }
                },
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(imageVector = Icons.Outlined.PhotoCamera, contentDescription = null, tint = CamGlow, modifier = Modifier.size(48.dp))
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "Allow camera access to scan your receipt",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "Allow Camera",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    modifier = Modifier
                        .clip(RoundedCornerShape(9999.dp))
                        .background(CamGreen)
                        .clickable { permissionLauncher.launch(Manifest.permission.CAMERA) }
                        .padding(horizontal = 20.dp, vertical = 10.dp)
                )
            }
        }

        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CamRoundButton(icon = Icons.Default.Close, description = "Close", onClick = onClose)
                Spacer(modifier = Modifier.weight(1f))
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(9999.dp))
                        .background(CamOverlay)
                        .border(1.dp, Color(0x6634D399), RoundedCornerShape(9999.dp))
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(CamGlow)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(text = "AI Vision On", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color.White)
                }
                Spacer(modifier = Modifier.weight(1f))
                CamRoundButton(
                    icon = if (isFlashOn) Icons.Outlined.FlashOn else Icons.Outlined.FlashOff,
                    description = "Flash",
                    tint = if (isFlashOn) CamGlow else Color.White,
                    onClick = { isFlashOn = !isFlashOn }
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = if (busy) "Reading your receipt..." else "Fit the receipt inside the frame",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                        modifier = Modifier
                            .clip(RoundedCornerShape(9999.dp))
                            .background(CamOverlay)
                            .padding(horizontal = 14.dp, vertical = 6.dp)
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.78f)
                            .aspectRatio(0.66f),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val length = size.minDimension * 0.14f
                            val stroke = 4.dp.toPx()
                            val color = if (busy) CamGlow else CamGreen
                            listOf(
                                Offset(0f, 0f) to Pair(Offset(length, 0f), Offset(0f, length)),
                                Offset(size.width, 0f) to Pair(Offset(size.width - length, 0f), Offset(size.width, length)),
                                Offset(0f, size.height) to Pair(Offset(length, size.height), Offset(0f, size.height - length)),
                                Offset(size.width, size.height) to Pair(Offset(size.width - length, size.height), Offset(size.width, size.height - length))
                            ).forEach { (corner, ends) ->
                                drawLine(color, corner, ends.first, stroke, StrokeCap.Round)
                                drawLine(color, corner, ends.second, stroke, StrokeCap.Round)
                            }
                        }
                        if (busy) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                CircularProgressIndicator(color = CamGlow, strokeWidth = 3.dp, modifier = Modifier.size(40.dp))
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = "Receipt Locked • Scanning",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(9999.dp))
                                        .background(Color(0xCC064E3B))
                                        .padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(CamOverlay)
                    .padding(horizontal = 24.dp, vertical = 20.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                CamSideAction(
                    icon = Icons.Outlined.PhotoLibrary,
                    label = "Gallery",
                    enabled = !busy,
                    onClick = { galleryLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
                )
                Box(
                    modifier = Modifier
                        .size(78.dp)
                        .clip(CircleShape)
                        .border(4.dp, Color.White, CircleShape)
                        .padding(8.dp)
                        .clip(CircleShape)
                        .background(if (busy) Color(0xFF6C7A71) else CamGreen)
                        .clickable(enabled = !busy) { capture() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(imageVector = Icons.Outlined.PhotoCamera, contentDescription = "Take photo", tint = Color.White, modifier = Modifier.size(28.dp))
                }
                CamSideAction(icon = Icons.Outlined.EditNote, label = "Manual Input", enabled = !busy, onClick = onManual)
            }
        }
    }
}

@Composable
private fun CamRoundButton(icon: ImageVector, description: String, onClick: () -> Unit, tint: Color = Color.White) {
    Box(
        modifier = Modifier
            .size(44.dp)
            .clip(CircleShape)
            .background(CamOverlay)
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Icon(imageVector = icon, contentDescription = description, tint = tint, modifier = Modifier.size(22.dp))
    }
}

@Composable
private fun CamSideAction(icon: ImageVector, label: String, enabled: Boolean, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .width(84.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(enabled = enabled) { onClick() }
            .padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(Color(0x33FFFFFF)),
            contentAlignment = Alignment.Center
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(24.dp))
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(text = label, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
    }
}
