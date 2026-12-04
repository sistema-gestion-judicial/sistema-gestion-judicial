package mx.edu.utez.judicial.tocas.dao;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import mx.edu.utez.judicial.tocas.model.Appeal;
import mx.edu.utez.judicial.tocas.model.AuditEntry;
import mx.edu.utez.judicial.tocas.model.Hearing;
import mx.edu.utez.judicial.tocas.model.Notification;
import mx.edu.utez.judicial.tocas.model.Resolution;
import mx.edu.utez.judicial.tocas.model.User;

/** Read-only view of the MemoryStore seed data, so MySQL can be loaded with exactly the same records. */
public final class SeedSnapshot {
    private SeedSnapshot() {}

    public static List<User> users() {
        List<User> l = new ArrayList<>(MemoryStore.get().users.values());
        l.sort(Comparator.comparingInt(User::getId));
        return l;
    }

    public static List<Appeal> appeals() {
        List<Appeal> l = new ArrayList<>(MemoryStore.get().appeals.values());
        l.sort(Comparator.comparingInt(Appeal::getId));
        return l;
    }

    public static List<Hearing> hearings() {
        List<Hearing> l = new ArrayList<>(MemoryStore.get().hearings);
        l.sort(Comparator.comparingInt(Hearing::getId));
        return l;
    }

    public static List<AuditEntry> audit() {
        List<AuditEntry> l = new ArrayList<>(MemoryStore.get().audit);
        l.sort(Comparator.comparingInt(AuditEntry::getId));
        return l;
    }

    public static List<Notification> notifications() {
        List<Notification> l = new ArrayList<>(MemoryStore.get().notifications);
        l.sort(Comparator.comparingInt(Notification::getId));
        return l;
    }

    public static List<Resolution> resolutions() {
        List<Resolution> l = new ArrayList<>(MemoryStore.get().resolutions.values());
        l.sort(Comparator.comparingInt(Resolution::getAppealId));
        return l;
    }
}
