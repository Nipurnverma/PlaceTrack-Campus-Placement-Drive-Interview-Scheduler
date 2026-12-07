package com.example.placetrack.controller;

import com.example.placetrack.model.entity.ActivityLog;
import com.example.placetrack.repository.ActivityLogRepository;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/activity")
public class ActivityController {
    private final ActivityLogRepository logs;
    public ActivityController(ActivityLogRepository logs) { this.logs = logs; }
    @GetMapping @Transactional(readOnly = true)
    public List<Map<String, Object>> recent() {
        return logs.findTop100ByOrderByCreatedAtDesc().stream().map(this::view).toList();
    }
    private Map<String, Object> view(ActivityLog l) {
        return Map.of("id", l.getId(), "actor", l.getActor() == null ? "System" : l.getActor().getFullName(),
                "action", l.getAction(), "entityType", l.getEntityType(), "entityId", l.getEntityId() == null ? 0L : l.getEntityId(),
                "note", l.getNote() == null ? "" : l.getNote(), "createdAt", l.getCreatedAt().toString());
    }
}
