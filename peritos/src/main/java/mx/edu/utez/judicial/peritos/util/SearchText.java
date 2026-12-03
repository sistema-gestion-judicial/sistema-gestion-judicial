package mx.edu.utez.judicial.peritos.util;

import java.text.Normalizer;
import java.util.Locale;

public final class SearchText {

    private SearchText() {
    }

    public static String key(String text) {
        if (text == null) {
            return "";
        }
        String withoutAccents = Normalizer.normalize(text, Normalizer.Form.NFD).replaceAll("\\p{M}+", "");
        return withoutAccents.trim().replaceAll("\\s+", " ").toLowerCase(Locale.ROOT);
    }
}
