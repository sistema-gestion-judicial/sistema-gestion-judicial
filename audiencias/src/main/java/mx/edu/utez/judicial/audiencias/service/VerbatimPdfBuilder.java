package mx.edu.utez.judicial.audiencias.service;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Generates a pure-Java PDF 1.4 document for the Verbatim editor using Helvetica with WinAnsiEncoding
 * so Spanish characters render accurately without external PDF libraries.
 */
public final class VerbatimPdfBuilder {

    private static final float PAGE_WIDTH = 612f;
    private static final float PAGE_HEIGHT = 792f;
    private static final float MARGIN_X = 56f;
    private static final float TOP_Y = 736f;
    private static final float BOTTOM_Y = 60f;
    private static final int BODY_WRAP = 82;

    private static final Pattern BLOCK_BREAK = Pattern.compile("(?is)</?(?:p|div|h[1-6]|tr|blockquote)[^>]*>|<br\\s*/?>");
    private static final Pattern LIST_ITEM = Pattern.compile("(?is)<li[^>]*>");
    private static final Pattern ANY_TAG = Pattern.compile("<[^>]+>");

    private VerbatimPdfBuilder() {
    }

    public static byte[] build(String caseNumber, String subtitle, String htmlContent) {
        return buildDocument("Verbatim de Audiencia", caseNumber, subtitle, htmlContent);
    }

    public static byte[] buildDocument(String title, String caseNumber, String subtitle, String htmlContent) {
        List<Line> lines = new ArrayList<>();
        lines.add(new Line(title == null || title.isBlank() ? "Documento" : title.trim(), true, 16f, 22f));
        if (caseNumber != null && !caseNumber.isBlank()) {
            lines.add(new Line("Expediente: " + caseNumber.trim(), true, 11f, 16f));
        }
        if (subtitle != null && !subtitle.isBlank()) {
            for (String wrapped : wrap(subtitle.trim(), BODY_WRAP)) {
                lines.add(new Line(wrapped, false, 10f, 14f));
            }
        }
        lines.add(new Line("", false, 11f, 12f));

        String plain = htmlToPlainText(htmlContent);
        if (plain.isEmpty()) {
            lines.add(new Line("(Sin contenido redactado)", false, 11f, 15f));
        } else {
            for (String paragraph : plain.split("\n", -1)) {
                if (paragraph.isBlank()) {
                    lines.add(new Line("", false, 11f, 10f));
                } else {
                    for (String wrapped : wrap(paragraph, BODY_WRAP)) {
                        lines.add(new Line(wrapped, false, 11f, 15f));
                    }
                }
            }
        }

        List<List<Line>> pages = paginate(lines);
        return assemblePdf(pages);
    }

    static String htmlToPlainText(String html) {
        if (html == null || html.isBlank()) {
            return "";
        }
        String text = html
            .replaceAll("(?is)<(script|style)[^>]*>.*?</\\1>", "")
            .replace("\r\n", "\n")
            .replace('\r', '\n');
        text = LIST_ITEM.matcher(text).replaceAll("\n- ");
        text = BLOCK_BREAK.matcher(text).replaceAll("\n");
        text = ANY_TAG.matcher(text).replaceAll("");
        text = decodeEntities(text);
        text = text.replaceAll("[ \\t]+", " ");
        text = text.replaceAll(" *\n *", "\n");
        text = text.replaceAll("\n{3,}", "\n\n");
        return text.trim();
    }

    private static String decodeEntities(String s) {
        return s.replace("&nbsp;", " ")
            .replace("&amp;", "&")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
            .replace("&aacute;", "á").replace("&Aacute;", "Á")
            .replace("&eacute;", "é").replace("&Eacute;", "É")
            .replace("&iacute;", "í").replace("&Iacute;", "Í")
            .replace("&oacute;", "ó").replace("&Oacute;", "Ó")
            .replace("&uacute;", "ú").replace("&Uacute;", "Ú")
            .replace("&ntilde;", "ñ").replace("&Ntilde;", "Ñ")
            .replace("&uuml;", "ü").replace("&Uuml;", "Ü");
    }

    private static List<String> wrap(String text, int maxChars) {
        List<String> out = new ArrayList<>();
        String remaining = text.trim();
        while (remaining.length() > maxChars) {
            int split = remaining.lastIndexOf(' ', maxChars);
            if (split <= 0) {
                split = maxChars;
            }
            out.add(remaining.substring(0, split).trim());
            remaining = remaining.substring(split).trim();
        }
        if (!remaining.isEmpty()) {
            out.add(remaining);
        }
        return out;
    }

    private static List<List<Line>> paginate(List<Line> lines) {
        List<List<Line>> pages = new ArrayList<>();
        List<Line> current = new ArrayList<>();
        float y = TOP_Y;
        for (Line line : lines) {
            if (y - line.leading() < BOTTOM_Y && !current.isEmpty()) {
                pages.add(current);
                current = new ArrayList<>();
                y = TOP_Y;
            }
            current.add(line);
            y -= line.leading();
        }
        if (current.isEmpty() || !pages.contains(current)) {
            pages.add(current);
        }
        return pages;
    }

    private static byte[] assemblePdf(List<List<Line>> pages) {
        // Object layout:
        // 1: Catalog, 2: Pages, 3: Helvetica (/F1), 4: Helvetica-Bold (/F2),
        // then for each page i: (5 + 2*i) Page, (6 + 2*i) Content stream
        List<String> objects = new ArrayList<>();
        objects.add("<< /Type /Catalog /Pages 2 0 R >>");

        StringBuilder kids = new StringBuilder();
        for (int i = 0; i < pages.size(); i++) {
            if (i > 0) kids.append(' ');
            kids.append(5 + 2 * i).append(" 0 R");
        }
        objects.add("<< /Type /Pages /Kids [" + kids + "] /Count " + pages.size() + " >>");
        objects.add("<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica /Encoding /WinAnsiEncoding >>");
        objects.add("<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica-Bold /Encoding /WinAnsiEncoding >>");

        for (int i = 0; i < pages.size(); i++) {
            int contentObjNum = 6 + 2 * i;
            String stream = buildPageStream(pages.get(i));
            int streamLen = stream.getBytes(StandardCharsets.ISO_8859_1).length;
            objects.add("<< /Type /Page /Parent 2 0 R /MediaBox [0 0 " + (int) PAGE_WIDTH + " " + (int) PAGE_HEIGHT
                + "] /Contents " + contentObjNum + " 0 R /Resources << /Font << /F1 3 0 R /F2 4 0 R >> >> >>");
            objects.add("<< /Length " + streamLen + " >>\nstream\n" + stream + "\nendstream");
        }

        ByteArrayOutputStream out = new ByteArrayOutputStream();
        writeAscii(out, "%PDF-1.4\n%\u00E2\u00E3\u00CF\u00D3\n");
        int[] offsets = new int[objects.size()];
        for (int i = 0; i < objects.size(); i++) {
            offsets[i] = out.size();
            writeAscii(out, (i + 1) + " 0 obj\n");
            byte[] objBytes = objects.get(i).getBytes(StandardCharsets.ISO_8859_1);
            out.writeBytes(objBytes);
            writeAscii(out, "\nendobj\n");
        }
        int xrefOffset = out.size();
        writeAscii(out, "xref\n0 " + (objects.size() + 1) + "\n0000000000 65535 f \n");
        for (int off : offsets) {
            writeAscii(out, String.format("%010d 00000 n \n", off));
        }
        writeAscii(out, "trailer\n<< /Size " + (objects.size() + 1) + " /Root 1 0 R >>\nstartxref\n"
            + xrefOffset + "\n%%EOF");
        return out.toByteArray();
    }

    private static String buildPageStream(List<Line> pageLines) {
        StringBuilder sb = new StringBuilder();
        float y = TOP_Y;
        for (Line line : pageLines) {
            if (!line.text().isEmpty()) {
                String font = line.bold() ? "/F2" : "/F1";
                sb.append("BT ").append(font).append(' ').append((int) line.fontSize())
                    .append(" Tf ").append((int) MARGIN_X).append(' ').append((int) y)
                    .append(" Td (").append(escapePdfText(line.text())).append(") Tj ET\n");
            }
            y -= line.leading();
        }
        return sb.toString();
    }

    private static String escapePdfText(String text) {
        StringBuilder sb = new StringBuilder(text.length());
        for (int i = 0; i < text.length(); i++) {
            char ch = text.charAt(i);
            if (ch == '\\' || ch == '(' || ch == ')') {
                sb.append('\\').append(ch);
            } else if (ch >= 32 && ch <= 255) {
                sb.append(ch);
            } else if (ch == '\u2013' || ch == '\u2014') {
                sb.append('-');
            } else if (ch == '\u2022') {
                sb.append('-');
            } else {
                sb.append(' ');
            }
        }
        return sb.toString();
    }

    private static void writeAscii(ByteArrayOutputStream out, String text) {
        out.writeBytes(text.getBytes(StandardCharsets.ISO_8859_1));
    }

    private record Line(String text, boolean bold, float fontSize, float leading) {
    }
}
