package com.clgspace.service;

import com.clgspace.entity.*;
import com.clgspace.enums.Enums.*;
import com.clgspace.repository.*;
import com.clgspace.exception.ApiException;
import org.springframework.stereotype.Service;

@Service
public class NotificationService {
    private final NotificationRepository notifications;
    private final UserRepository users;
    private final AuditLogRepository audit;
    public NotificationService(NotificationRepository n, UserRepository u, AuditLogRepository a) { notifications = n; users = u; audit = a; }

    public void send(Long userId, String message, String link) {
        var n = new Notification();
        n.userId = userId; n.message = message; n.link = link;
        notifications.save(n);
    }
    public void admins(String message) { users.admins().forEach(a -> send(a.id, message, "/admin")); }
    public void audit(User actor, String action, String target) {
        var log = new AuditLog();
        log.actorId = actor.id; log.action = action; log.target = target;
        audit.save(log);
    }
}
