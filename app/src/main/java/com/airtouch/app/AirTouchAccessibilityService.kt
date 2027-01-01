package com.airtouch.app
import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Path
import android.view.accessibility.AccessibilityEvent
class AirTouchAccessibilityService : AccessibilityService() {
 override fun onAccessibilityEvent(event: AccessibilityEvent?) = Unit
 override fun onInterrupt() = Unit
 override fun onServiceConnected() { super.onServiceConnected(); instance = this }
 override fun onDestroy() { if (instance === this) instance = null; super.onDestroy() }
 private fun tap(nx: Float, ny: Float) {
  val m = resources.displayMetrics
  val x = nx.coerceIn(0f,1f) * m.widthPixels
  val y = ny.coerceIn(0f,1f) * m.heightPixels
  val p = Path().apply { moveTo(x,y); lineTo(x+1f,y+1f) }
  dispatchGesture(GestureDescription.Builder().addStroke(GestureDescription.StrokeDescription(p,0,90)).build(),null,null)
 }
 companion object {
  @Volatile private var instance: AirTouchAccessibilityService? = null
  fun performTap(x: Float,y: Float) { instance?.tap(x,y) }
 }
}