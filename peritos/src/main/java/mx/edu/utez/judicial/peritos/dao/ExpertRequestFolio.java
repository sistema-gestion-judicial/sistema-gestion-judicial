package mx.edu.utez.judicial.peritos.dao;

import java.util.regex.Pattern;

public final class ExpertRequestFolio {

    public static final Pattern FORMAT = Pattern.compile("PER-\\d{4}-\\d{4,}");

    private ExpertRequestFolio() {
    }

    public static String of(int year, int sequence) {
        return String.format("PER-%d-%04d", year, sequence);
    }
}
