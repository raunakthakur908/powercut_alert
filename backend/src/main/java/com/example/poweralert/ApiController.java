package com.example.poweralert;
import org.springframework.web.bind.annotation.*;
import java.util.Map;
@RestController
@RequestMapping("/api")
public class ApiController {
 private final PowerMonitor monitor;
 public ApiController(PowerMonitor monitor) { this.monitor=monitor; }
 @GetMapping("/status") public Map<String,Object> status() { return monitor.status(); }
 @PostMapping("/ack") public Map<String,String> acknowledge() { monitor.acknowledge(); return Map.of("message","Acknowledged"); }
}
