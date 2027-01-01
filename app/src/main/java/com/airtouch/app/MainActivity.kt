package com.airtouch.app
import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Canvas
import android.graphics.Color
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.core.content.ContextCompat
import com.google.mediapipe.framework.image.BitmapImageBuilder
import com.google.mediapipe.tasks.core.BaseOptions
import com.google.mediapipe.tasks.vision.core.RunningMode
import com.google.mediapipe.tasks.vision.handlandmarker.HandLandmarker
import com.google.mediapipe.tasks.vision.handlandmarker.HandLandmarkerResult
import java.util.concurrent.Executors
import kotlin.math.hypot

class MainActivity : AppCompatActivity() {
 private lateinit var preview: PreviewView
 private lateinit var cursor: CursorView
 private lateinit var status: TextView
 private var provider: ProcessCameraProvider? = null
 private var landmarker: HandLandmarker? = null
 private val executor = Executors.newSingleThreadExecutor()
 @Volatile private var tracking = false
 @Volatile private var pinched = false
 private var lastTap = 0L
 private var sx = 0f
 private var sy = 0f
 private val permission = registerForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
  if(ok) startCamera() else status.text = "اسمح بالكاميرا حتى يتعرف التطبيق على اليد"
 }
 override fun onCreate(savedInstanceState: Bundle?) {
  super.onCreate(savedInstanceState); buildUi()
  if(ContextCompat.checkSelfPermission(this,Manifest.permission.CAMERA)==PackageManager.PERMISSION_GRANTED) startCamera()
  else permission.launch(Manifest.permission.CAMERA)
 }
 private fun buildUi() {
  val root=LinearLayout(this).apply { orientation=LinearLayout.VERTICAL; setPadding(22,24,22,20); setBackgroundColor(Color.rgb(8,11,20)) }
  val title=TextView(this).apply { text="AIR TOUCH"; textSize=28f; gravity=Gravity.CENTER; setTextColor(Color.WHITE) }
  val sub=TextView(this).apply { text="حرّك إصبعك بالهواء للتحكّم"; textSize=15f; gravity=Gravity.CENTER; setTextColor(Color.rgb(98,230,255)); setPadding(0,6,0,14) }
  val frame=FrameLayout(this)
  preview=PreviewView(this).apply { scaleType=PreviewView.ScaleType.FILL_CENTER; implementationMode=PreviewView.ImplementationMode.COMPATIBLE }
  cursor=CursorView(this); frame.addView(preview,FrameLayout.LayoutParams(-1,-1)); frame.addView(cursor,FrameLayout.LayoutParams(-1,-1))
  status=TextView(this).apply { text="نجهّز الكاميرا ونموذج اليد…"; textSize=14f; gravity=Gravity.CENTER; setTextColor(Color.WHITE); setPadding(8,12,8,10) }
  val toggle=Button(this).apply { text="تشغيل تتبّع اليد"; setOnClickListener { tracking=!tracking; text=if(tracking) "إيقاف التتبّع" else "تشغيل تتبّع اليد"; status.text=if(tracking) "ارفع السبابة أمام الكاميرا" else "التتبّع متوقف"; if(!tracking) cursor.hide() } }
  val access=Button(this).apply { text="تفعيل التحكم بالنظام"; setOnClickListener { startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) } }
  val guide=TextView(this).apply { text="☝ السبابة: تحريك المؤشر  •  🤏 ضم الإبهام والسبابة: نقرة"; textSize=13f; gravity=Gravity.CENTER; setTextColor(Color.LTGRAY); setPadding(4,8,4,4) }
  root.addView(title); root.addView(sub); root.addView(frame,LinearLayout.LayoutParams(-1,0,1f)); root.addView(status); root.addView(toggle); root.addView(access); root.addView(guide); setContentView(root)
 }
 private fun setupLandmarker() {
  try {
   val base=BaseOptions.builder().setModelAssetPath("hand_landmarker.task").build()
   val opts=HandLandmarker.HandLandmarkerOptions.builder().setBaseOptions(base).setRunningMode(RunningMode.LIVE_STREAM).setNumHands(1)
    .setMinHandDetectionConfidence(0.55f).setMinHandPresenceConfidence(0.55f).setMinTrackingConfidence(0.55f)
    .setResultListener { result, inputImage -> try { handleResult(result) } finally { inputImage.close() } }
    .setErrorListener { e -> runOnUiThread { status.text="خطأ بالتعرّف: ${e.message}" } }.build()
   landmarker=HandLandmarker.createFromOptions(this,opts)
   runOnUiThread { status.text="جاهز — شغّل التتبّع وخلّي يدك واضحة" }
  } catch(e:Exception) { runOnUiThread { status.text="فشل تحميل نموذج اليد: ${e.message}" } }
 }
 private fun startCamera() {
  executor.execute { if(landmarker==null) setupLandmarker() }
  val future=ProcessCameraProvider.getInstance(this)
  future.addListener({
   val cp=future.get(); provider=cp
   val cameraPreview=Preview.Builder().build().also { it.setSurfaceProvider(preview.surfaceProvider) }
   val analysis=ImageAnalysis.Builder().setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST).setOutputImageFormat(ImageAnalysis.OUTPUT_IMAGE_FORMAT_RGBA_8888).build()
   analysis.setAnalyzer(executor) { image ->
    try {
     if(tracking && landmarker!=null) {
      val plane=image.planes[0]
      val source=plane.buffer
      val rowStride=plane.rowStride
      val pixelStride=plane.pixelStride
      val packed=java.nio.ByteBuffer.allocateDirect(image.width*image.height*4)
      val row=ByteArray(rowStride)
      for(y in 0 until image.height) {
       source.position(y*rowStride)
       source.get(row,0,rowStride.coerceAtMost(source.limit()-y*rowStride))
       for(x in 0 until image.width) {
        val offset=x*pixelStride
        packed.put(row[offset]); packed.put(row[offset+1]); packed.put(row[offset+2]); packed.put(row[offset+3])
       }
      }
      packed.rewind()
      val bmp=Bitmap.createBitmap(image.width,image.height,Bitmap.Config.ARGB_8888)
      bmp.copyPixelsFromBuffer(packed)
      val matrix=Matrix().apply { postRotate(image.imageInfo.rotationDegrees.toFloat()); postScale(-1f,1f) }
      val rotated=Bitmap.createBitmap(bmp,0,0,bmp.width,bmp.height,matrix,true)
      bmp.recycle()
      val mpImage=BitmapImageBuilder(rotated).build()
      try {
       landmarker?.detectAsync(mpImage,System.currentTimeMillis())
      } catch(e:Exception) {
       mpImage.close()
       throw e
      }
     }
    } catch(_:Exception) { } finally { image.close() }
   }
   try { cp.unbindAll(); cp.bindToLifecycle(this,CameraSelector.DEFAULT_FRONT_CAMERA,cameraPreview,analysis); status.text="الكاميرا تعمل — المعالجة محلية على الجهاز" }
   catch(e:Exception) { status.text="تعذّر تشغيل الكاميرا: ${e.localizedMessage}" }
  },ContextCompat.getMainExecutor(this))
 }
 private fun handleResult(result:HandLandmarkerResult) {
  if(!tracking || result.landmarks().isEmpty()) { runOnUiThread { cursor.hide() }; return }
  val p=result.landmarks()[0]; if(p.size<21) return
  val i=p[8]; val t=p[4]; val w=p[0]; val m=p[9]
  val scale=hypot((m.x()-w.x()).toDouble(),(m.y()-w.y()).toDouble()).toFloat().coerceAtLeast(0.04f)
  val ratio=hypot((t.x()-i.x()).toDouble(),(t.y()-i.y()).toDouble()).toFloat()/scale
  val x=(1f-i.x()).coerceIn(0f,1f); val y=i.y().coerceIn(0f,1f)
  sx+=(x-sx)*0.38f; sy+=(y-sy)*0.38f
  val nowPinch=if(pinched) ratio<0.43f else ratio<0.27f
  if(nowPinch && !pinched) { val now=System.currentTimeMillis(); if(now-lastTap>450) { lastTap=now; AirTouchAccessibilityService.performTap(sx,sy) } }
  pinched=nowPinch
  runOnUiThread { cursor.show(sx,sy,pinched); status.text=if(pinched) "نقرة — افتح الأصابع لإعادة التفعيل" else "تم رصد اليد • قرّب الإبهام والسبابة للنقر" }
 }
 override fun onDestroy() { tracking=false; provider?.unbindAll(); landmarker?.close(); executor.shutdown(); super.onDestroy() }
}
private class CursorView(context:android.content.Context):View(context) {
 private val paint=Paint(Paint.ANTI_ALIAS_FLAG); private var visible=false; private var x=0f; private var y=0f; private var down=false
 fun show(nx:Float,ny:Float,pressed:Boolean) { x=nx*width; y=ny*height; down=pressed; visible=true; invalidate() }
 fun hide() { visible=false; invalidate() }
 override fun onDraw(c:Canvas) { super.onDraw(c); if(!visible)return; paint.style=Paint.Style.FILL; paint.color=if(down) Color.WHITE else Color.rgb(98,230,255); c.drawCircle(x,y,16f,paint); paint.style=Paint.Style.STROKE; paint.strokeWidth=3f; paint.color=Color.WHITE; c.drawCircle(x,y,23f,paint) }
}