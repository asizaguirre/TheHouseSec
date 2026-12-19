package com.thehousesec.management;
import com.thehousesec.common.dto.CameraConfigDto; import jakarta.validation.Valid;
import org.springframework.http.*; import org.springframework.web.bind.annotation.*;
import java.util.*;
@RestController public class CameraController {
    private final CameraService service;
    public CameraController(CameraService service) { this.service = service; }
    @GetMapping("/api/cameras") public List<CameraDtos.CameraResponse> list() {
        return service.list().stream().map(CameraDtos.CameraResponse::of).toList(); }
    @GetMapping("/api/cameras/{id}") public CameraDtos.CameraResponse get(@PathVariable UUID id) {
        return CameraDtos.CameraResponse.of(service.get(id)); }
    @PostMapping("/api/cameras") public ResponseEntity<CameraDtos.CameraResponse> create(@Valid @RequestBody CameraDtos.CameraRequest r) {
        return ResponseEntity.status(HttpStatus.CREATED).body(CameraDtos.CameraResponse.of(service.create(r))); }
    @PutMapping("/api/cameras/{id}") public CameraDtos.CameraResponse update(@PathVariable UUID id, @Valid @RequestBody CameraDtos.CameraRequest r) {
        return CameraDtos.CameraResponse.of(service.update(id, r)); }
    @DeleteMapping("/api/cameras/{id}") public ResponseEntity<Void> delete(@PathVariable UUID id) {
        service.delete(id); return ResponseEntity.noContent().build(); }
    /** Service-to-service only: the gateway does not route /internal/**. */
    @GetMapping("/internal/cameras") public List<CameraConfigDto> internal() { return service.internalConfigs(); }
    @ExceptionHandler(NoSuchElementException.class)
    public ResponseEntity<Map<String,String>> notFound(NoSuchElementException e) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("error", e.getMessage())); }
}
