package com.example.ilactakip

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.util.Size
import android.view.View
import androidx.activity.enableEdgeToEdge
import androidx.annotation.OptIn
import androidx.appcompat.app.AppCompatActivity
import androidx.camera.core.CameraSelector
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

class TaramaActivity : AppCompatActivity() {

    private lateinit var onizleme: PreviewView
    private lateinit var yurutucu: ExecutorService
    private val bulundu = AtomicBoolean(false)
    private val tarayici by lazy {
        BarcodeScanning.getClient(
            BarcodeScannerOptions.Builder()
                .setBarcodeFormats(Barcode.FORMAT_DATA_MATRIX)
                .build()
        )
    }

    private fun dp(x: Int) = (x * resources.displayMetrics.density).toInt()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_tarama)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.taramaKok)) { _, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            findViewById<View>(R.id.ustSerit).setPadding(
                dp(16), bars.top + dp(12), dp(16), dp(12)
            )
            insets
        }

        findViewById<View>(R.id.btnKapat).setOnClickListener { finish() }
        onizleme = findViewById(R.id.onizleme)
        yurutucu = Executors.newSingleThreadExecutor()

        val izinVar = ContextCompat.checkSelfPermission(
            this, Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED
        if (!izinVar) {
            finish()
            return
        }
        kameraBaslat()
    }

    @OptIn(ExperimentalGetImage::class)
    private fun kameraBaslat() {
        val saglayici = ProcessCameraProvider.getInstance(this)
        saglayici.addListener({
            val kamera = saglayici.get()

            val onizlemeKullanimi = Preview.Builder().build().also {
                it.setSurfaceProvider(onizleme.surfaceProvider)
            }

            val cozunurluk = ResolutionSelector.Builder()
                .setResolutionStrategy(
                    ResolutionStrategy(
                        Size(1920, 1080),
                        ResolutionStrategy.FALLBACK_RULE_CLOSEST_HIGHER_THEN_LOWER
                    )
                )
                .build()

            val analiz = ImageAnalysis.Builder()
                .setResolutionSelector(cozunurluk)
                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                .build()

            analiz.setAnalyzer(yurutucu) { kare ->
                val medya = kare.image
                if (medya == null || bulundu.get()) {
                    kare.close()
                    return@setAnalyzer
                }
                val goruntu = InputImage.fromMediaImage(medya, kare.imageInfo.rotationDegrees)
                tarayici.process(goruntu)
                    .addOnSuccessListener { liste ->
                        val ham = liste.firstOrNull { it.rawValue != null }?.rawValue
                        if (ham != null && bulundu.compareAndSet(false, true)) {
                            setResult(RESULT_OK, Intent().putExtra("karekod", ham))
                            finish()
                        }
                    }
                    .addOnCompleteListener { kare.close() }
            }

            kamera.unbindAll()
            kamera.bindToLifecycle(
                this, CameraSelector.DEFAULT_BACK_CAMERA, onizlemeKullanimi, analiz
            )
        }, ContextCompat.getMainExecutor(this))
    }

    override fun onDestroy() {
        super.onDestroy()
        if (::yurutucu.isInitialized) yurutucu.shutdown()
        tarayici.close()
    }
}