package com.thehousesec.common.event;
/** Central RabbitMQ topology names shared by every microservice. */
public final class EventTopics {
    public static final String EXCHANGE = "thehousesec.events";
    public static final String CAMERA_DISCOVERED = "camera.discovered";
    public static final String MOTION_DETECTED = "motion.detected";
    public static final String RECORDING_COMPLETED = "recording.completed";
    private EventTopics() {}
}
