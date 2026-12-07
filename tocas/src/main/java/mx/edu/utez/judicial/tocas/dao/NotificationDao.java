package mx.edu.utez.judicial.tocas.dao;

import mx.edu.utez.judicial.tocas.dao.jdbc.JdbcLegacyStore;
import mx.edu.utez.judicial.tocas.db.Persistence;
import mx.edu.utez.judicial.tocas.model.Notification;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Hybrid: MySQL when available, MemoryStore otherwise (see Persistence). */
public class NotificationDao {

    /** Newest first. */
    public List<Notification> findByUser(int userId) {
        return Persistence.call(() -> JdbcLegacyStore.notificationsByUser(userId), () -> {
            List<Notification> result = new ArrayList<>();
            for (Notification n : MemoryStore.get().notifications) {
                if (n.getUserId() == userId) result.add(n);
            }
            result.sort(Comparator.comparing(Notification::getCreatedAt).reversed());
            return result;
        });
    }

    public Notification findById(int id) {
        return Persistence.call(() -> JdbcLegacyStore.notificationById(id).orElse(null), () -> {
            for (Notification n : MemoryStore.get().notifications) {
                if (n.getId() == id) return n;
            }
            return null;
        });
    }

    public Notification add(Notification notification) {
        return Persistence.call(() -> {
            JdbcLegacyStore.addNotification(notification);
            return notification;
        }, () -> {
            notification.setId(MemoryStore.get().notificationSeq.incrementAndGet());
            MemoryStore.get().notifications.add(notification);
            return notification;
        });
    }

    /** The caller already did n.setRead(true); this makes it permanent in MySQL. */
    public void markRead(Notification notification) {
        Persistence.run(() -> JdbcLegacyStore.markNotificationRead(notification.getId()), () -> notification.setRead(true));
    }

    public void markAllRead(int userId) {
        Persistence.run(() -> JdbcLegacyStore.markAllNotificationsRead(userId), () -> {
            for (Notification n : MemoryStore.get().notifications) {
                if (n.getUserId() == userId) n.setRead(true);
            }
        });
    }
}
