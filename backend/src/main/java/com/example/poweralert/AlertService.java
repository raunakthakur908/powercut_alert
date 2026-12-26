package com.example.poweralert;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;
@Service
public class AlertService {
 private final JavaMailSender mail;
 @Value("${alert.enabled:false}") boolean enabled;
 @Value("${alert.from:}") String from;
 @Value("${alert.to:}") String to;
 public AlertService(JavaMailSender mail) { this.mail=mail; }
 public void send(String subject,String body) {
  System.out.println("ALERT: "+subject+" - "+body);
  if(!enabled || from.isBlank() || to.isBlank()) return;
  try { SimpleMailMessage m=new SimpleMailMessage(); m.setFrom(from); m.setTo(to.split(",")); m.setSubject(subject); m.setText(body); mail.send(m); }
  catch(Exception e) { System.err.println("Email failed: "+e.getMessage()); }
 }
}
