package com.example.placetrack.service;

import com.example.placetrack.model.entity.ActivityLog;
import com.example.placetrack.model.entity.UserAccount;
import com.example.placetrack.repository.ActivityLogRepository;
import org.springframework.stereotype.Service;

@Service
public class AuditService {
    private final ActivityLogRepository logs;
    public AuditService(ActivityLogRepository logs) { this.logs = logs; }
    public void record(UserAccount actor, String action, String entityType, Long entityId, String note) {
        ActivityLog log = new ActivityLog();
        log.setActor(actor); log.setAction(action); log.setEntityType(entityType);
        log.setEntityId(entityId); log.setNote(note);
        logs.save(log);
    }
}
