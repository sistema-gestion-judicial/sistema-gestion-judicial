package mx.edu.utez.judicial.tocas.service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

/**
 * Single source for "today", in Mexico City. A demo date can be fixed with TOCAS_DEMO_TODAY or demo.today in
 * app.properties; by default it is the real date.
 */
public final class AppClock {
    private static final java.time.ZoneId MEXICO_CITY = java.time.ZoneId.of("America/Mexico_City");

    private AppClock() {}

    public static LocalDate today() {
        String env = System.getenv("TOCAS_DEMO_TODAY");
        String fixed = env != null && !env.isBlank() ? env.trim() : AppConfig.get("demo.today", "");
        return fixed.isEmpty() ? LocalDate.now(MEXICO_CITY) : LocalDate.parse(fixed);
    }

    public static LocalDateTime now() {
        return LocalDateTime.of(today(), LocalTime.now(MEXICO_CITY).withNano(0));
    }
}
