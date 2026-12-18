package com.equilux.app.feature.fuel

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.core.content.ContextCompat
import com.google.mlkit.vision.barcode.BarcodeScanner
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import java.util.concurrent.Executors

class BarcodeScanActivity : ComponentActivity() {
    private lateinit var previewView: PreviewView
    private val executor = Executors.newSingleThreadExecutor()
    private var scanner: BarcodeScanner? = null
    private var lastCode = ""
    private var lastAt = 0L
    private val permissionLauncher = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            startCamera()
        } else {
            finishWithMessage("Camera permission is needed to scan barcodes.")
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        previewView = PreviewView(this)
        setContentView(previewView)
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
            startCamera()
        } else {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    private fun startCamera() {
        val providerFuture = ProcessCameraProvider.getInstance(this)
        providerFuture.addListener(
            {
                runCatching {
                    val provider = providerFuture.get()
                    val preview = Preview.Builder().build().also { it.surfaceProvider = previewView.surfaceProvider }
                    val analysis = ImageAnalysis.Builder().build().apply {
                        setAnalyzer(executor) { image -> analyze(image) }
                    }
                    provider.unbindAll()
                    provider.bindToLifecycle(this, CameraSelector.DEFAULT_BACK_CAMERA, preview, analysis)
                }.onFailure {
                    finishWithMessage("Could not start the camera.")
                }
            },
            ContextCompat.getMainExecutor(this),
        )
    }

    private fun analyze(image: ImageProxy) {
        val bmp = runCatching { image.toBitmap() }.getOrNull()
        if (bmp == null) {
            image.close()
            return
        }
        val activeScanner = scanner ?: BarcodeScanning
            .getClient(
                BarcodeScannerOptions
                    .Builder()
                    .setBarcodeFormats(
                        Barcode.FORMAT_EAN_13,
                        Barcode.FORMAT_EAN_8,
                        Barcode.FORMAT_UPC_A,
                        Barcode.FORMAT_UPC_E,
                    ).build(),
            ).also { scanner = it }
        val input = InputImage.fromBitmap(bmp, image.imageInfo.rotationDegrees)
        activeScanner
            .process(input)
            .addOnSuccessListener { codes ->
                val code = codes.firstOrNull { !it.rawValue.isNullOrBlank() }?.rawValue
                val now = System.currentTimeMillis()
                if (code != null && (code != lastCode || now - lastAt > 1500L)) {
                    lastCode = code
                    lastAt = now
                    runOnUiThread {
                        setResult(RESULT_OK, Intent().putExtra(EXTRA_CODE, code))
                        finish()
                    }
                }
            }.addOnCompleteListener { image.close() }
    }

    private fun finishWithMessage(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
        setResult(RESULT_CANCELED)
        finish()
    }

    override fun onDestroy() {
        executor.shutdown()
        scanner?.close()
        super.onDestroy()
    }

    companion object {
        const val EXTRA_CODE = "barcode_code"

        fun intent(context: Context): Intent = Intent(context, BarcodeScanActivity::class.java)
    }
}
