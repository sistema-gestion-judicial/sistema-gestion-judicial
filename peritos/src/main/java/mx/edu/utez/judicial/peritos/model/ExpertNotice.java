package mx.edu.utez.judicial.peritos.model;

import java.time.LocalDateTime;

public record ExpertNotice(String title, String detail, LocalDateTime at, String link, String icon, boolean unread) {

    public ExpertNotice seen(LocalDateTime seenAt) {
        return new ExpertNotice(title, detail, at, link, icon, seenAt == null || at.isAfter(seenAt));
    }

    public String getTitle() {
        return title;
    }

    public String getDetail() {
        return detail;
    }

    public String getLink() {
        return link;
    }

    public String getIcon() {
        return icon;
    }

    public boolean isUnread() {
        return unread;
    }
}
