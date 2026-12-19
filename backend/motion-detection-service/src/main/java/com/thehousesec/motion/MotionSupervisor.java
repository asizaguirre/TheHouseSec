package com.thehousesec.motion;
import com.thehousesec.common.dto.CameraConfigDto;
import org.slf4j.*; import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.scheduling.annotation.Scheduled; import org.springframework.stereotype.Component;
import jakarta.annotation.PreDestroy;
import java.util.*; import java.util.concurrent.*;
/** Keeps one MotionWorker per enabled camera, reconciled every refresh cycle. */
@Component public class MotionSupervisor {
    private static final Logger log = LoggerFactory.getLogger(MotionSupervisor.class);
    private final CameraCatalogClient catalog; private final MotionProperties props; private final RabbitTemplate rabbit;
    private final ConcurrentMap<UUID, MotionWorker> workers = new ConcurrentHashMap<>();
    private final ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor();
    public MotionSupervisor(CameraCatalogClient catalog, MotionProperties props, RabbitTemplate rabbit) {
        this.catalog = catalog; this.props = props; this.rabbit = rabbit;
    }
    @Scheduled(fixedDelayString = "${thehousesec.motion.refresh-seconds:30}000", initialDelay = 3000)
    public void reconcile() {
        List<CameraConfigDto> cameras = catalog.enabledCameras();
        Set<UUID> wanted = new HashSet<>();
        for (CameraConfigDto cam : cameras) {
            wanted.add(cam.id());
            MotionWorker existing = workers.get(cam.id());
            boolean changed = existing != null && !existing.camera().rtspUrl().equals(cam.rtspUrl());
            if (existing == null || changed) {
                if (existing != null) existing.stop();
                MotionWorker worker = new MotionWorker(cam, props, rabbit);
                workers.put(cam.id(), worker); executor.submit(worker);
                log.info("Motion worker started for {}", cam.name());
            }
        }
        workers.keySet().removeIf(id -> {
            if (wanted.contains(id)) return false;
            workers.get(id).stop(); log.info("Motion worker stopped for removed camera {}", id); return true;
        });
    }
    public Collection<MotionWorker> workers() { return workers.values(); }
    @PreDestroy void shutdown() { workers.values().forEach(MotionWorker::stop); executor.shutdownNow(); }
}
