package com.thehousesec.discovery.controller;
import com.thehousesec.discovery.model.*; import com.thehousesec.discovery.service.CameraDiscoveryService;
import org.springframework.http.*; import org.springframework.web.bind.annotation.*;
import java.util.*;
/**
 * REST API (through the gateway: /api/discovery/discover, /api/discovery/cameras/found).
 * GET triggers a scan with configured credentials; POST allows per-scan overrides.
 */
@RestController public class DiscoveryController {
    private final CameraDiscoveryService service;
    public DiscoveryController(CameraDiscoveryService service) { this.service = service; }
    @GetMapping({"/discover", "/api/discovery/discover"})
    public ScanResult discover() { return service.discover(null); }
    @PostMapping({"/discover", "/api/discovery/discover"})
    public ScanResult discover(@RequestBody(required = false) ScanRequest req) { return service.discover(req); }
    @GetMapping({"/cameras/found", "/api/discovery/cameras/found"})
    public List<DiscoveredCamera> found() { return service.foundCameras(); }
    @ExceptionHandler(IllegalStateException.class)
    public ResponseEntity<Map<String,String>> conflict(IllegalStateException e) {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of("error", e.getMessage())); }
    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String,String>> badRequest(IllegalArgumentException e) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Map.of("error", e.getMessage())); }
}
