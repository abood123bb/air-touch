package com.airtouch.app

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import android.view.Gravity
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.camera.core.CameraSelector
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.core.content.ContextCompat

class MainActivity : AppCompatActivity() {
    private lateinit var previewView: PreviewView
    private lateinit var status: TextView
    private var trackingRequested = false

    private val permission = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) startCamera() else status.text = "نحتاج صلاحية الكاميرا حتى نبدأ"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        buildScreen()
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
            startCamera()
        } else permission.launch(Manifest.permission.CAMERA)
    }

    private fun buildScreen() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(28, 30, 28, 24)
            setBackgroundColor(android.graphics.Color.rgb(8, 11, 20))
        }
        val heading = TextView(this).apply {
            text = "AIR TOUCH"
            textSize = 27f
            gravity = Gravity.CENTER
            setTextColor(android.graphics.Color.WHITE)
        }
        val subtitle = TextView(this).apply {
            text = "تحكّم بإيدك… بدون لمس"
            textSize = 15f
            gravity = Gravity.CENTER
            setTextColor(android.graphics.Color.rgb(98, 230, 255))
            setPadding(0, 8, 0, 20)
        }
        previewView = PreviewView(this).apply {
            scaleType = PreviewView.ScaleType.FILL_CENTER
            setBackgroundColor(android.graphics.Color.rgb(20, 25, 38))
        }
        status = TextView(this).apply {
            text = "الكاميرا جاهزة — مرحلة تتبّع اليد قيد الإضافة"
            textSize = 14f
            gravity = Gravity.CENTER
            setTextColor(android.graphics.Color.WHITE)
            setPadding(8, 18, 8, 18)
        }
        val toggle = Button(this).apply {
            text = "تشغيل / إيقاف التجربة"
            setOnClickListener {
                trackingRequested = !trackingRequested
                text = if (trackingRequested) "إيقاف التجربة" else "تشغيل / إيقاف التجربة"
                status.text = if (trackingRequested) "المعاينة تعمل. التعرّف على اليد لم يُفعّل بعد." else "تم إيقاف التجربة"
            }
        }
        root.addView(heading, LinearLayout.LayoutParams(-1, -2))
        root.addView(subtitle, LinearLayout.LayoutParams(-1, -2))
        root.addView(previewView, LinearLayout.LayoutParams(-1, 0, 1f))
        root.addView(status, LinearLayout.LayoutParams(-1, -2))
        root.addView(toggle, LinearLayout.LayoutParams(-1, -2))
        setContentView(root)
    }

    private fun startCamera() {
        val future = ProcessCameraProvider.getInstance(this)
        future.addListener({
            val provider = future.get()
            val preview = Preview.Builder().build().also { it.surfaceProvider = previewView.surfaceProvider }
            try {
                provider.unbindAll()
                provider.bindToLifecycle(this, CameraSelector.DEFAULT_FRONT_CAMERA, preview)
                status.text = "الكاميرا الأمامية تعمل — الفيديو يبقى على الجهاز"
            } catch (e: Exception) {
                status.text = "تعذّر تشغيل الكاميرا: ${e.localizedMessage ?: "خطأ غير معروف"}"
            }
        }, ContextCompat.getMainExecutor(this))
    }
}
