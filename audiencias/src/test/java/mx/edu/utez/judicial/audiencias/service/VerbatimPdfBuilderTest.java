package mx.edu.utez.judicial.audiencias.service;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;

class VerbatimPdfBuilderTest {

    @Test
    void buildsValidPdfWithSpanishTextAndPagination() {
        StringBuilder html = new StringBuilder("<p><strong>RESULTANDO</strong></p>");
        for (int i = 0; i < 65; i++) {
            html.append("<p>Párrafo número ").append(i + 1)
                .append(" con texto de prueba (acuerdo) y acentos: áéíóú ñ.</p>");
        }
        byte[] pdf = VerbatimPdfBuilder.build("DE-2026-12-00001", "DE-2026-12-00001 · Juzgado 12", html.toString());
        String raw = new String(pdf, StandardCharsets.ISO_8859_1);

        assertTrue(raw.startsWith("%PDF-1.4\n"));
        assertFalse(raw.contains("/Count 1 >>"));
        assertTrue(raw.matches("(?s).*?/Count [2-9]\\d* >>.*"));
        assertTrue(raw.contains("Verbatim de Audiencia"));
        assertTrue(raw.endsWith("%%EOF"));
    }

    @Test
    void stripsHtmlAndDecodesEntities() {
        String plain = VerbatimPdfBuilder.htmlToPlainText("<p>Hola&nbsp;<b>mundo</b></p><ul><li>Uno</li><li>Dos</li></ul>");
        assertTrue(plain.contains("Hola mundo"));
        assertTrue(plain.contains("- Uno"));
        assertTrue(plain.contains("- Dos"));
    }
}
