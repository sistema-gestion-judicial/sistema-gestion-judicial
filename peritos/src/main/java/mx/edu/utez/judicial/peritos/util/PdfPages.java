package mx.edu.utez.judicial.peritos.util;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class PdfPages {

    private static final Pattern PAGE = Pattern.compile("/Type\\s*/Page(?![a-zA-Z])");

    private PdfPages() {
    }

    public static int count(Path file) {
        try {
            return count(Files.readAllBytes(file));
        } catch (IOException e) {
            return 0;
        }
    }

    public static int count(byte[] data) {
        Matcher matcher = PAGE.matcher(new String(data, StandardCharsets.ISO_8859_1));
        int pages = 0;
        while (matcher.find()) {
            pages++;
        }
        return pages;
    }
}
