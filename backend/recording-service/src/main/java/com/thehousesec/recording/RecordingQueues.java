package com.thehousesec.recording;
import com.thehousesec.common.event.EventTopics;
import org.springframework.amqp.core.*; import org.springframework.context.annotation.*;
@Configuration public class RecordingQueues {
    public static final String MOTION_QUEUE = "recording.motion-detected";
    @Bean Queue motionQueue() { return QueueBuilder.durable(MOTION_QUEUE).build(); }
    @Bean Binding motionBinding(Queue motionQueue, TopicExchange eventsExchange) {
        return BindingBuilder.bind(motionQueue).to(eventsExchange).with(EventTopics.MOTION_DETECTED); }
}
