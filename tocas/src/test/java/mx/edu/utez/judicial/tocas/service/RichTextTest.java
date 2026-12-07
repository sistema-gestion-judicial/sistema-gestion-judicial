package mx.edu.utez.judicial.tocas.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class RichTextTest {

    @Test
    void keepsTheFormattingOfTheEditor() {
        String html = "<p style=\"text-align:center\"><b>Se admite</b> la <font size=\"5\" color=\"#b3261e\">prueba</font></p>"
            + "<ul><li><i>uno</i></li></ul><span style=\"color: rgb(30, 85, 148); font-size: large\">azul</span>";

        String clean = RichText.sanitize(html);

        assertTrue(clean.contains("<p style=\"text-align:center;\">"));
        assertTrue(clean.contains("<b>Se admite</b>"));
        assertTrue(clean.contains("<font size=\"5\" color=\"#b3261e\">prueba</font>"));
        assertTrue(clean.contains("<ul><li><i>uno</i></li></ul>"));
        assertTrue(clean.contains("<span style=\"color:rgb(30,85,148);font-size:large;\">azul</span>"));
    }

    @Test
    void removesScriptsLinksImagesAndEventHandlers() {
        String html = "Texto<script>alert(1)</script><img src=x onerror=alert(2)><a href=\"javascript:alert(3)\">enlace</a>"
            + "<b onclick=\"alert(4)\" style=\"background:url(x)\">negrita</b><!-- nota --><style>p{}</style>";

        String clean = RichText.sanitize(html);

        assertEquals("Texto enlace<b>negrita</b>".replace(" ", ""), clean.replace(" ", ""));
        assertFalse(clean.toLowerCase().contains("alert"));
        assertFalse(clean.contains("onclick"));
        assertFalse(clean.contains("<img"));
        assertFalse(clean.contains("<a"));
    }

    @Test
    void rejectsSizesAndColorsOutsideTheAllowedValues() {
        String clean = RichText.sanitize("<font size=\"9\" color=\"red;background:url(x)\">x</font>");

        assertEquals("<font>x</font>", clean);
    }

    @Test
    void plainTextCountsOnlyTheVisibleWords() {
        assertEquals("Uno dos & tres", RichText.plain("<p>Uno</p><p><b>dos</b>&nbsp;&amp; tres</p>"));
        assertEquals("", RichText.plain("<p><br></p>"));
        assertEquals("", RichText.plain(null));
    }

    @Test
    void oldPlainRecordsAreEscapedAndKeepTheirLineBreaks() {
        assertEquals("Línea 1<br>Línea 2 &lt;sin etiquetas&gt; &amp; &quot;fin&quot;",
            RichText.toHtml("Línea 1\nLínea 2 <sin etiquetas> & \"fin\""));
        assertEquals("<b>dos</b>", RichText.toHtml("<b onclick=\"x\">dos</b>"));
    }
}
