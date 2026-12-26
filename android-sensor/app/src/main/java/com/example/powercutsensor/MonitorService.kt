package com.example.powercutsensor
import android.app.*
import android.content.*
import android.os.BatteryManager
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import org.eclipse.paho.client.mqttv3.*
import java.time.Instant

class MonitorService : Service() {
 companion object {
  // Replace with your PC's Wi-Fi IPv4 address. Do not use localhost here.
  private const val BROKER_HOST="192.168.1.10"
  private const val TOPIC="home/medical/power"
  private const val DEVICE_ID="old-phone-01"
  private const val CHANNEL="power_sensor"
 }
 private var mqtt:MqttClient?=null
 private var receiver:BroadcastReceiver?=null
 private var previous:Boolean?=null

 override fun onCreate() {
  super.onCreate()
  createChannel()
  startForeground(1,notification("Monitoring phone charging"))
  connectMqtt()
  registerPowerReceiver()
  val battery=registerReceiver(null,IntentFilter(Intent.ACTION_BATTERY_CHANGED))
  if(battery!=null) publishState(isCharging(battery))
 }
 private fun connectMqtt() {
  Thread {
   try {
    mqtt=MqttClient("tcp://$BROKER_HOST:1883","phone-$DEVICE_ID-"+System.currentTimeMillis())
    val options=MqttConnectOptions().apply { isAutomaticReconnect=true; isCleanSession=true }
    mqtt?.connect(options)
   } catch(e:Exception) { android.util.Log.e("PowerSensor","MQTT connect failed: ${e.message}") }
  }.start()
 }
 private fun registerPowerReceiver() {
  receiver=object:BroadcastReceiver() {
   override fun onReceive(context:Context?,intent:Intent?) {
    if(intent?.action==Intent.ACTION_POWER_CONNECTED) publishState(true)
    if(intent?.action==Intent.ACTION_POWER_DISCONNECTED) publishState(false)
   }
  }
  val f=IntentFilter().apply { addAction(Intent.ACTION_POWER_CONNECTED); addAction(Intent.ACTION_POWER_DISCONNECTED) }
  if(Build.VERSION.SDK_INT>=33) registerReceiver(receiver,f,Context.RECEIVER_NOT_EXPORTED)
  else @Suppress("DEPRECATION") registerReceiver(receiver,f)
 }
 private fun isCharging(i:Intent):Boolean {
  val status=i.getIntExtra(BatteryManager.EXTRA_STATUS,-1)
  val plugged=i.getIntExtra(BatteryManager.EXTRA_PLUGGED,0)
  return status==BatteryManager.BATTERY_STATUS_CHARGING || status==BatteryManager.BATTERY_STATUS_FULL || plugged!=0
 }
 @Synchronized private fun publishState(charging:Boolean) {
  if(previous==charging) return
  previous=charging
  val event=if(charging) "POWER_RESTORED" else "POWER_CUT"
  val battery=registerReceiver(null,IntentFilter(Intent.ACTION_BATTERY_CHANGED))
  val level=battery?.getIntExtra(BatteryManager.EXTRA_LEVEL,-1) ?: -1
  val payload="{\\"deviceId\\":\\"$DEVICE_ID\\",\\"event\\":\\"$event\\",\\"timestamp\\":\\"${Instant.now()}\\",\\"batteryPercent\\":$level}"
  Thread {
   try {
    val c=mqtt
    if(c!=null && c.isConnected) c.publish(TOPIC,MqttMessage(payload.toByteArray()).apply { qos=1 })
    else android.util.Log.w("PowerSensor","MQTT offline; event not delivered: $payload")
   } catch(e:Exception) { android.util.Log.e("PowerSensor","Publish failed: ${e.message}") }
  }.start()
  getSystemService(NotificationManager::class.java).notify(1,notification(if(charging) "Mains power appears restored" else "Phone charger power lost"))
 }
 private fun createChannel() {
  if(Build.VERSION.SDK_INT>=26) getSystemService(NotificationManager::class.java).createNotificationChannel(NotificationChannel(CHANNEL,"Power monitoring",NotificationManager.IMPORTANCE_LOW))
 }
 private fun notification(message:String):Notification =
  NotificationCompat.Builder(this,CHANNEL).setContentTitle("Home Medical Power Sensor").setContentText(message).setSmallIcon(android.R.drawable.ic_lock_power_off).setOngoing(true).build()
 override fun onStartCommand(intent:Intent?,flags:Int,startId:Int)=START_STICKY
 override fun onDestroy() {
  try { receiver?.let { unregisterReceiver(it) } } catch(_:Exception) {}
  try { mqtt?.disconnect(); mqtt?.close() } catch(_:Exception) {}
  super.onDestroy()
 }
 override fun onBind(intent:Intent?):IBinder?=null
}
