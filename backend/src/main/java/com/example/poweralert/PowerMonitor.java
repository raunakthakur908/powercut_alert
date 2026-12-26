package com.example.poweralert;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.annotation.PreDestroy;
import org.eclipse.paho.client.mqttv3.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.*;

@Component
public class PowerMonitor {
 private final AlertService alerts;
 private final ScheduledExecutorService timer=Executors.newScheduledThreadPool(1);
 private final ObjectMapper mapper=new ObjectMapper();
 private volatile boolean cut=false, acknowledged=false;
 private volatile String lastEvent="WAITING_FOR_PHONE", lastTime="", device="unknown";
 private volatile int phoneBattery=-1;
 private volatile long outageStart=0;
 @Value("${backup.battery-wh:600}") double batteryWh;
 @Value("${backup.usable-fraction:0.8}") double usable;
 @Value("${backup.load-watts:300}") double load;
 private MqttClient mqtt;

 public PowerMonitor(AlertService alerts,@Value("${mqtt.broker}") String broker,@Value("${mqtt.topic}") String topic) {
  this.alerts=alerts;
  try {
   mqtt=new MqttClient(broker,"server-"+System.currentTimeMillis());
   MqttConnectOptions options=new MqttConnectOptions(); options.setAutomaticReconnect(true); options.setCleanSession(true);
   mqtt.connect(options);
   mqtt.subscribe(topic,(t,msg)->receive(new String(msg.getPayload())));
   System.out.println("MQTT subscribed to "+topic);
  } catch(Exception e) { System.err.println("MQTT connection failed: "+e.getMessage()); }
 }
 private synchronized void receive(String payload) {
  try {
   JsonNode n=mapper.readTree(payload);
   String event=n.path("event").asText();
   device=n.path("deviceId").asText("unknown");
   phoneBattery=n.path("batteryPercent").asInt(-1);
   lastTime=n.path("timestamp").asText(Instant.now().toString());
   lastEvent=event;
   if("POWER_CUT".equals(event) && !cut) {
    cut=true; acknowledged=false; outageStart=System.currentTimeMillis();
    alerts.send("POWER CUT ALERT","Power cut detected by "+device+". Estimated backup: "+estimatedMinutes()+" minutes.");
    timer.schedule(()->{if(cut&&!acknowledged) alerts.send("URGENT ALERT","No acknowledgement after 1 minute. Check immediately.");},1,TimeUnit.MINUTES);
    timer.schedule(()->{if(cut&&!acknowledged) alerts.send("CRITICAL ALERT","No acknowledgement after 3 minutes. Check immediately.");},3,TimeUnit.MINUTES);
   } else if("POWER_RESTORED".equals(event) && cut) {
    cut=false; acknowledged=false;
    alerts.send("POWER RESTORED","Mains power appears restored. Verify the person and equipment in person.");
   }
  } catch(Exception e) { System.err.println("Invalid MQTT message: "+e.getMessage()); }
 }
 public synchronized void acknowledge() {
  acknowledged=true;
  alerts.send("Alert acknowledged","A family member acknowledged the alert. Please verify the situation in person.");
 }
 public long estimatedMinutes() { return load<=0?0:Math.max(0,Math.round((batteryWh*usable/load)*60)); }
 public Map<String,Object> status() {
  return Map.of("powerCut",cut,"acknowledged",acknowledged,"lastEvent",lastEvent,"lastEventTime",lastTime,
   "deviceId",device,"phoneBatteryPercent",phoneBattery,"estimatedBackupMinutes",estimatedMinutes(),
   "outageDurationSeconds",cut?(System.currentTimeMillis()-outageStart)/1000:0);
 }
 @PreDestroy public void close() {
  timer.shutdownNow();
  try { if(mqtt!=null&&mqtt.isConnected()) mqtt.disconnect(); } catch(Exception ignored) {}
 }
}
