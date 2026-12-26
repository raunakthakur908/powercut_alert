package com.example.powercutsensor
import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
class MainActivity : Activity() {
 override fun onCreate(savedInstanceState: Bundle?) {
  super.onCreate(savedInstanceState)
  val title=TextView(this).apply { text="Home Medical Power Sensor\\n\\nKeep this phone plugged into mains."; textSize=20f; setPadding(24,40,24,20) }
  val note=TextView(this).apply { text="Detects charging changes on this phone only. It does not measure oxygen flow or UPS battery."; setPadding(24,10,24,20) }
  val start=Button(this).apply { text="Start monitoring" }
  val stop=Button(this).apply { text="Stop monitoring" }
  start.setOnClickListener {
   if(Build.VERSION.SDK_INT>=33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED) requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS),5)
   val i=Intent(this,MonitorService::class.java)
   if(Build.VERSION.SDK_INT>=26) startForegroundService(i) else startService(i)
  }
  stop.setOnClickListener { stopService(Intent(this,MonitorService::class.java)) }
  setContentView(LinearLayout(this).apply { orientation=LinearLayout.VERTICAL; addView(title); addView(note); addView(start); addView(stop) })
 }
}
