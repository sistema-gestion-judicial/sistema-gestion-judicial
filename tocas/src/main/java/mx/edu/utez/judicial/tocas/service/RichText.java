package mx.edu.utez.judicial.tocas.service;

import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Text written with the rich text editors (resolution and hearing record). Only simple formatting survives:
 * bold, italics, underline, lists, paragraphs, alignment, font size (1 to 7) and font color (#RRGGBB or rgb()).
 * No scripts, no links, no other attributes.
 */
public final class RichText {
    private static final Set<String> ALLOWED_TAGS = Set.of("b", "i", "u", "strong", "em", "ul", "ol", "li", "br", "p", "div", "span", "font");
    private static final Pattern TAG = Pattern.compile("<(/?)([a-zA-Z0-9]+)([^>]*)>");
    private static final Pattern EDITOR_TAG = Pattern.compile("(?i)</?(b|i|u|strong|em|ul|ol|li|br|p|div|span|font)\\b[^>]*>");
    private static final Pattern ALIGN = Pattern.compile("text-align\\s*:\\s*(left|right|center|justify)");
    private static final Pattern ALIGN_ATTR = Pattern.compile("align\\s*=\\s*[\"']?(left|right|center|justify)");
    private static final Pattern SIZE_ATTR = Pattern.compile("size\\s*=\\s*[\"']?([1-7])");
    private static final Pattern COLOR_ATTR = Pattern.compile("color\\s*=\\s*[\"']?(#[0-9a-fA-F]{6}|#[0-9a-fA-F]{3})");
    private static final Pattern CSS_COLOR = Pattern.compile("(?<![-a-z])color\\s*:\\s*(#[0-9a-fA-F]{3,6}|rgb\\(\\s*\\d{1,3}\\s*,\\s*\\d{1,3}\\s*,\\s*\\d{1,3}\\s*\\))");
    private static final Pattern CSS_SIZE = Pattern.compile("font-size\\s*:\\s*(x-small|small|medium|large|x-large|xx-large|xxx-large)");

    private RichText() {}

    /** Keeps only the allowed formatting. */
    public static String sanitize(String html) {
        if (html == null) return "";
        String s = html.replaceAll("(?is)<(script|style)[^>]*>.*?</\\1>", "").replaceAll("(?s)<!--.*?-->", "");
        Matcher m = TAG.matcher(s);
        StringBuilder sb = new StringBuilder();
        while (m.find()) {
            String tag = m.group(2).toLowerCase();
            String attrs = m.group(3);
            String replacement = "";
            if (ALLOWED_TAGS.contains(tag)) {
                if (!m.group(1).isEmpty()) {
                    replacement = "</" + tag + ">";
                } else {
                    StringBuilder r = new StringBuilder("<").append(tag);
                    if (tag.equals("font")) {
                        Matcher size = SIZE_ATTR.matcher(attrs);
                        Matcher color = COLOR_ATTR.matcher(attrs);
                        if (size.find()) r.append(" size=\"").append(size.group(1)).append('"');
                        if (color.find()) r.append(" color=\"").append(color.group(1)).append('"');
                    }
                    StringBuilder style = new StringBuilder();
                    Matcher a = ALIGN.matcher(attrs);
                    Matcher al = ALIGN_ATTR.matcher(attrs);
                    if (a.find()) style.append("text-align:").append(a.group(1)).append(';');
                    else if (al.find() && !tag.equals("font")) style.append("text-align:").append(al.group(1)).append(';');
                    Matcher cc = CSS_COLOR.matcher(attrs);
                    if (cc.find()) style.append("color:").append(cc.group(1).replace(" ", "")).append(';');
                    Matcher cs = CSS_SIZE.matcher(attrs);
                    if (cs.find()) style.append("font-size:").append(cs.group(1)).append(';');
                    if (!style.isEmpty()) r.append(" style=\"").append(style).append('"');
                    replacement = r.append(tag.equals("br") ? ">" : ">").toString();
                }
            }
            m.appendReplacement(sb, Matcher.quoteReplacement(replacement));
        }
        m.appendTail(sb);
        return sb.toString().trim();
    }

    /** The text without tags, for counting and for short summaries. */
    public static String plain(String html) {
        if (html == null) return "";
        return html.replaceAll("(?i)<br\\s*/?>|</p>|</div>|</li>", " ").replaceAll("<[^>]*>", "")
            .replace("&nbsp;", " ").replace("&lt;", "<").replace("&gt;", ">").replace("&quot;", "\"").replace("&#39;", "'")
            .replace("&amp;", "&").replaceAll("\\s+", " ").trim();
    }

    /**
     * HTML to show a stored text: records written with the editor are sanitized again; plain records
     * (written before the editor, or sent through the API) are escaped and keep their line breaks.
     */
    public static String toHtml(String text) {
        if (text == null) return "";
        if (EDITOR_TAG.matcher(text).find()) return sanitize(text);
        return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;")
            .replace("\r\n", "\n").replace("\n", "<br>");
    }
}
