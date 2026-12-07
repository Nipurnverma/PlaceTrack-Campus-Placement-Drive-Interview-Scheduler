package com.example.placetrack.websocket;

import com.example.placetrack.dto.ApiDtos.EventMessage;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Component;
import java.time.LocalDateTime;
import java.util.Map;

@Component
public class PlacementEventPublisher {
    private final SimpMessagingTemplate messaging;
    public PlacementEventPublisher(SimpMessagingTemplate messaging) { this.messaging = messaging; }
    public void driveEvent(String event, Long driveId, String message, Map<String, Object> data) {
        messaging.convertAndSend("/topic/drives", new EventMessage(event, driveId, null, message, LocalDateTime.now(), data));
    }
    public void studentEvent(String event, Long studentId, Long entityId, String message, Map<String, Object> data) {
        messaging.convertAndSend("/topic/student/" + studentId,
                new EventMessage(event, entityId, studentId, message, LocalDateTime.now(), data));
    }
}
