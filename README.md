# Power Cut Alert prototype

Safety: this is NOT a medical-grade alarm. The phone only detects whether its own charger has lost power. It does not detect oxygen flow, concentrator operation, or actual UPS battery state. Never rely on this as the only protection; use approved backup power and emergency arrangements.

Requirements: JDK 17, Maven, Docker Desktop, VS Code (Extension Pack for Java), Android Studio/Android SDK. Edit Java/Kotlin in VS Code; Android Studio is the easiest way to sync and build the APK.

1. From project root: `docker compose up -d`
2. Open backend folder in terminal: `mvn spring-boot:run`
3. Dashboard: http://localhost:8080
4. In Android Studio open android-sensor, sync Gradle. In MonitorService.kt replace BROKER_HOST with your PC's Wi-Fi IPv4 address (Windows: `ipconfig`; not localhost).
5. Allow inbound TCP 1883 in Windows Firewall on Private network. Keep phone and PC on same Wi-Fi.
6. Build APK using Android Studio > Build > Build APK(s), install on old phone. Plug phone into mains, tap Start monitoring, keep foreground notification visible. Disable battery optimization if possible.

Estimated runtime formula: (batteryWh * usableFraction / loadWatts) * 60. Demo values are 600Wh, 0.8 and 300W in application.properties. Replace with verified values from the actual backup system and equipment documentation. It is an estimate, not a live battery reading.

Test MQTT if mosquitto-clients is installed:
`mosquitto_pub -h localhost -t home/medical/power -m "{\"deviceId\":\"test\",\"event\":\"POWER_CUT\",\"timestamp\":\"2026-12-25T10:00:00Z\",\"batteryPercent\":80}"`
Change event to POWER_RESTORED to test restoration. Acknowledge in dashboard to stop escalation.

Email is optional. Without SMTP configuration, alerts appear in backend terminal. To enable, set ALERT_EMAIL_ENABLED=true, SPRING_MAIL_HOST, SPRING_MAIL_PORT, SPRING_MAIL_USERNAME, SPRING_MAIL_PASSWORD, ALERT_FROM and ALERT_RECIPIENTS environment variables. Use an app password; never commit credentials.
