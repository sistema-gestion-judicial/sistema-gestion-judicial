package mx.edu.utez.judicial.peritos.model;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

public class Notice {

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final String title;
    private final String detail;
    private final LocalDate date;
    private final String link;

    public Notice(String title, String detail, LocalDate date, String link) {
        this.title = title;
        this.detail = detail;
        this.date = date;
        this.link = link;
    }

    public String getTitle() {
        return title;
    }

    public String getDetail() {
        return detail;
    }

    public LocalDate getDate() {
        return date;
    }

    public String getDateText() {
        return date.format(DATE);
    }

    public String getLink() {
        return link;
    }
}
