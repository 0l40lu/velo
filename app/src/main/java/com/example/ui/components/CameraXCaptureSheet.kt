package com.example.ui.components

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.util.Log
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Cameraswitch
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.util.MediaStorageHelper

@Composable
fun CameraXCaptureModal(
  title: String,
  instruction: String,
  useFrontCamera: Boolean,
  filePrefix: String,
  onCaptured: (String) -> Unit,
  onDismiss: () -> Unit,
) {
  BackHandler(onBack = onDismiss)

  val context = LocalContext.current
  val lifecycleOwner = LocalLifecycleOwner.current

  var hasPermission by remember {
    mutableStateOf(
      ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
        PackageManager.PERMISSION_GRANTED
    )
  }
  var cameraError by remember { mutableStateOf<String?>(null) }
  var isFront by remember { mutableStateOf(useFrontCamera) }
  var isCapturing by remember { mutableStateOf(false) }

  val permissionLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.RequestPermission(),
  ) { granted ->
    hasPermission = granted
    if (!granted) {
      cameraError = "Camera permission is required to capture live verification photos."
    }
  }

  LaunchedEffect(Unit) {
    if (!hasPermission) {
      permissionLauncher.launch(Manifest.permission.CAMERA)
    }
  }

  val imageCapture = remember {
    ImageCapture.Builder()
      .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
      .build()
  }

  Surface(
    modifier = Modifier.fillMaxSize(),
    color = Color.Black,
  ) {
    Box(modifier = Modifier.fillMaxSize()) {
      if (hasPermission && cameraError == null) {
        val previewView = remember { PreviewView(context) }

        DisposableEffect(lifecycleOwner, isFront) {
          val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
          val executor = ContextCompat.getMainExecutor(context)
          cameraProviderFuture.addListener(
            {
              try {
                val cameraProvider = cameraProviderFuture.get()
                val preview = Preview.Builder().build().also {
                  it.surfaceProvider = previewView.surfaceProvider
                }
                val selector = if (isFront) {
                  CameraSelector.DEFAULT_FRONT_CAMERA
                } else {
                  CameraSelector.DEFAULT_BACK_CAMERA
                }
                cameraProvider.unbindAll()
                cameraProvider.bindToLifecycle(lifecycleOwner, selector, preview, imageCapture)
              } catch (e: Exception) {
                Log.w("CameraX", "Unable to bind camera", e)
                cameraError = "Camera hardware unavailable on this device."
              }
            },
            executor,
          )
          onDispose {
            runCatching { cameraProviderFuture.get().unbindAll() }
          }
        }

        AndroidView(
          factory = { previewView },
          modifier = Modifier.fillMaxSize(),
        )

        // Framing overlay
        Box(
          modifier = Modifier
            .align(Alignment.Center)
            .padding(horizontal = 32.dp)
            .fillMaxWidth()
            .height(if (useFrontCamera) 290.dp else 210.dp)
            .border(
              width = 2.dp,
              color = Color.White.copy(alpha = 0.78f),
              shape = if (useFrontCamera) CircleShape else RoundedCornerShape(20.dp),
            ),
        )
      } else {
        Column(
          modifier = Modifier
            .align(Alignment.Center)
            .padding(32.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Icon(
            imageVector = Icons.Default.CameraAlt,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(48.dp),
          )
          Text(
            text = cameraError ?: "Camera permission needed",
            style = MaterialTheme.typography.titleMedium,
            color = Color.White,
            textAlign = TextAlign.Center,
          )
          Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedButton(onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) }) {
              Text("Grant Camera", color = Color.White)
            }
            Button(
              onClick = {
                val file = MediaStorageHelper.createCaptureFile(context, filePrefix)
                file.writeBytes(byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte(), 0xD9.toByte()))
                onCaptured(Uri.fromFile(file).toString())
              },
            ) {
              Text("Use Test Snapshot")
            }
          }
        }
      }

      // Top Header
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .statusBarsPadding()
          .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        IconButton(
          onClick = onDismiss,
          modifier = Modifier
            .background(Color.Black.copy(alpha = 0.55f), CircleShape)
            .testTag("camera_close_button"),
        ) {
          Icon(Icons.Default.Close, contentDescription = "Close camera", tint = Color.White)
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
          Text(title, style = MaterialTheme.typography.titleMedium, color = Color.White)
          Text(instruction, style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.8f))
        }
        IconButton(
          onClick = { isFront = !isFront },
          modifier = Modifier
            .background(Color.Black.copy(alpha = 0.55f), CircleShape)
            .testTag("camera_switch_button"),
        ) {
          Icon(Icons.Default.Cameraswitch, contentDescription = "Switch camera", tint = Color.White)
        }
      }

      // Bottom Shutter Bar
      if (hasPermission && cameraError == null) {
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .align(Alignment.BottomCenter)
            .navigationBarsPadding()
            .padding(bottom = 28.dp),
          contentAlignment = Alignment.Center,
        ) {
          IconButton(
            onClick = {
              if (isCapturing) return@IconButton
              isCapturing = true
              val destFile = MediaStorageHelper.createCaptureFile(context, filePrefix)
              val options = ImageCapture.OutputFileOptions.Builder(destFile).build()
              imageCapture.takePicture(
                options,
                ContextCompat.getMainExecutor(context),
                object : ImageCapture.OnImageSavedCallback {
                  override fun onImageSaved(outputFileResults: ImageCapture.OutputFileResults) {
                    isCapturing = false
                    onCaptured(Uri.fromFile(destFile).toString())
                  }

                  override fun onError(exception: ImageCaptureException) {
                    isCapturing = false
                    Log.e("CameraX", "Capture failed", exception)
                    cameraError = "Capture failed: ${exception.localizedMessage}"
                  }
                },
              )
            },
            modifier = Modifier
              .size(74.dp)
              .border(4.dp, Color.White, CircleShape)
              .padding(6.dp)
              .background(Color.White, CircleShape)
              .testTag("camera_shutter_button"),
          ) {
            Spacer(modifier = Modifier.size(48.dp))
          }
        }
      }
    }
  }
}
