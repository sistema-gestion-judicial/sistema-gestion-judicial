package mx.edu.utez.judicial.tocas.service;

import mx.edu.utez.judicial.tocas.db.Persistence;
import mx.edu.utez.judicial.tocas.db.TocasDaos;
import mx.edu.utez.judicial.tocas.domain.Domain.VisualConfig;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.regex.Pattern;

/**
 * Institutional colors (DFR "Configuración visual institucional"). The admin changes them in the Apariencia tab; every
 * page then overrides the CSS variables of styles.css with them. The palette the table was created with (guinda and
 * dorado) is treated as "not customized", so the Figma palette stays until the admin saves one.
 */
public final class ThemeService {
    private static final Logger LOG = Logger.getLogger(ThemeService.class.getName());
    private static final Pattern COLOR = Pattern.compile("^#[0-9A-Fa-f]{6}$");
    private static final long CACHE_MILLIS = 30_000;

    /** Figma palette: what styles.css already shows. */
    public static final VisualConfig DEFAULT = new VisualConfig(null, "#2E3B2B", "#DBE3D6", "#F7F5F3", "#1E5594", "#BF9B6C", "#2F7A4B");
    /** Row created by V001 before this screen existed. */
    private static final VisualConfig SEEDED = new VisualConfig(null, "#8A1538", "#B38E5D", "#F5F5F5", "#1E88E5", "#F9A825", "#2E7D32");

    private static volatile VisualConfig ramConfig;
    private static volatile VisualConfig cached;
    private static volatile long cachedAt;

    private ThemeService() {}

    /** The colors in use (the Figma palette when none was saved). */
    public static VisualConfig current() {
        if (cached != null && System.currentTimeMillis() - cachedAt < CACHE_MILLIS) return cached;
        VisualConfig v = null;
        try {
            v = Persistence.isMySql() ? TocasDaos.visualConfig().get() : ramConfig;
        } catch (RuntimeException e) {
            LOG.log(Level.INFO, "Visual config not available: " + e.getMessage());
        }
        if (v == null || sameColors(v, SEEDED) || !valid(v)) v = DEFAULT;
        cached = v;
        cachedAt = System.currentTimeMillis();
        return v;
    }

    /** Saves the six colors (validated #RRGGBB); the logo is kept. */
    public static VisualConfig save(Map<String, String> colors) {
        VisualConfig cur = current();
        VisualConfig next = new VisualConfig(cur.logoUrl(),
            pick(colors, "colorPrincipal"), pick(colors, "colorSecundario"), pick(colors, "colorFondo"),
            pick(colors, "colorNueva"), pick(colors, "colorProxima"), pick(colors, "colorConcluida"));
        if (Persistence.isMySql()) TocasDaos.visualConfig().update(next);
        else ramConfig = next;
        cached = null;
        return current();
    }

    public static Map<String, String> asMap(VisualConfig v) {
        Map<String, String> m = new LinkedHashMap<>();
        m.put("colorPrincipal", v.colorPrincipal());
        m.put("colorSecundario", v.colorSecundario());
        m.put("colorFondo", v.colorFondo());
        m.put("colorNueva", v.colorNueva());
        m.put("colorProxima", v.colorProxima());
        m.put("colorConcluida", v.colorConcluida());
        return m;
    }

    /** CSS that overrides the palette, or "" while the Figma palette is in use. */
    public static String css(String contextPath) {
        VisualConfig v = current();
        String img = contextPath + "/assets/img/figma/";
        if (sameColors(v, DEFAULT)) return "";
        String p = v.colorPrincipal(), s = v.colorSecundario(), f = v.colorFondo();
        String n = v.colorNueva(), u = v.colorProxima(), c = v.colorConcluida();
        return ":root{--dark:" + p + ";--olive:color-mix(in srgb," + p + " 62%,#fff);"
            + "--sage:" + s + ";--sage-2:color-mix(in srgb," + s + " 90%,#000);--sage-3:color-mix(in srgb," + s + " 72%,#000);"
            + "--accent-rgb:" + accentRgb(p, s) + ";--sage-l1:color-mix(in srgb," + s + " 55%,#fff);--sage-l2:color-mix(in srgb," + s + " 75%,#fff);"
            + "--sage-l3:color-mix(in srgb," + s + " 92%,#fff);--sage-l4:color-mix(in srgb," + s + " 35%,#fff);"
            + "--bg:" + f + ";--info:color-mix(in srgb," + n + " 85%,#000);--blue:var(--info);"
            + "--ok-text:color-mix(in srgb," + c + " 85%,#000);--ok-dot:" + c + ";--green:var(--ok-text);--tan:" + u + ";"
            // the translucent tints of styles.css (rgba(var(--…-rgb), alpha)): shadows, glass, rows, headers
            + "--dark-rgb:" + triplet(p, 0) + ";--olive-rgb:" + triplet(p, 0.38) + ";--sage-rgb:" + triplet(s, 0)
            + ";--sage-l1-rgb:" + triplet(s, 0.45) + ";" + figmaTints(p, s) + "}"
            + "body{background-color:" + f + ";}"
            + ".login-body{background:color-mix(in srgb," + f + " 70%," + s + ");}"
            + ".tag.tag-blue{background:color-mix(in srgb," + n + " 14%,#fff);--rim-c:" + n + ";}"
            + ".tag.tag-tan{background:color-mix(in srgb," + u + " 18%,#fff);--rim-c:" + u + ";}"
            + ".tag.tag-green{background:color-mix(in srgb," + c + " 14%,#fff);--rim-c:" + c + ";}"
            + ".cal-day.up,.lg.up{background:color-mix(in srgb," + u + " 22%,#fff);}"
            + ".cal-day.done,.lg.done{background:color-mix(in srgb," + c + " 18%,#fff);}"
            // Figma artwork painted in green (stripes seen through the glass, avatar circle, login panel): the pictures stay,
            // so the glass keeps its light and shade, and a "color" blend gives them the hue of the main color.
            // The mask (the same picture) keeps the transparent parts of the stripes transparent.
            // (the #theme-tint filter of svg(): a two-tone recolor that keeps the light, the shade and the transparency
            // of the picture, so it works with any color; the sidebar keeps its liquid-glass filter first)
            + ".bg-stripes,.login-body::before,.login-body::after{filter:url(#theme-tint);}"
            + ".sidebar::after{filter:url(#sb-glass) url(#theme-tint);}"
            + ".sb-brand img,.logo-box img{filter:url(#theme-tint);}"
            // the green stripes painted inside the hero picture: only colored pixels change (grays, so the statue and
            // the building, stay as they are)
            + ".hero{filter:url(#theme-hero);}"
            + ".avatar{background-image:linear-gradient(" + p + "," + p + "),url('" + img + "circulo-perfil.svg')!important;"
            + "background-size:100% 100%!important;background-blend-mode:color;background-color:" + p + ";color:#fff;}"
            + ".login-left{background:linear-gradient(rgba(0,0,0,.25),rgba(0,0,0,.25)),linear-gradient(" + p + "," + p + "),"
            + "url('" + img + "login-panel.png') 21.7% 0/cover no-repeat,linear-gradient(90deg,color-mix(in srgb," + p + " 80%,#000)," + p + ");"
            + "background-blend-mode:normal,color,normal,normal;}"
            + buttons(p, s)
            // the glass of the menu: same white reflections, translucent tint of the secondary color
            + ".sidebar{background:linear-gradient(180deg,rgba(255,255,255,.4),rgba(255,255,255,0) 35%,rgba(255,255,255,.24)),"
            + "color-mix(in srgb," + s + " 55%,transparent)!important;}"
            + ".sidebar::before{background:linear-gradient(180deg,transparent,color-mix(in srgb," + p + " 14%,transparent))!important;}"
            + ".sb-link.active{background:color-mix(in srgb," + s + " 75%,transparent)!important;border-color:color-mix(in srgb," + p + " 60%,#fff)!important;}";
    }

    /**
     * Glass borders and states of buttons, pager and cards. Figma draws them with the green of the palette
     * (#73D395 / #7FCC9A on the main button, #6F7F6A on the secondary one, #2E3B2B on the cards); here the
     * same gradients take light and translucent tones of the institutional colors.
     */
    private static String buttons(String p, String s) {
        String light = "color-mix(in srgb," + p + " 55%,#fff)";      // where Figma uses #73D395
        String lighter = "color-mix(in srgb," + p + " 40%,rgba(255,255,255,.82))"; // #7FCC9A at 82 %
        String hover = "color-mix(in srgb," + p + " 86%,#fff)";
        String pressed = "color-mix(in srgb," + p + " 62%,#000)";
        return ".btn-dark-g{--rim:linear-gradient(170deg,rgba(255,255,255,.9) 0%," + light + " 39.3%," + lighter + " 71.4%);"
            + "background:linear-gradient(180deg,rgba(255,255,255,.044) 0%,rgba(255,255,255,0) 55%)," + p + ";}"
            + ".btn-dark-g:hover{background:linear-gradient(180deg,rgba(255,255,255,.056) 0%,rgba(255,255,255,0) 55%)," + hover + ";}"
            + ".btn-dark-g:active,.btn-dark-g.btn:active{background:" + pressed + ";}"
            + ".btn-outline-g{--rim:linear-gradient(170deg,#fff 0%,color-mix(in srgb," + p + " 70%,transparent) 39.3%,rgba(255,255,255,.9) 71.4%);}"
            + ".btn-outline-g:hover{background:linear-gradient(rgba(255,255,255,.12),rgba(255,255,255,.12)),color-mix(in srgb," + s + " 85%,transparent);}"
            + ".btn-outline-g:active,.btn-outline-g.btn:active{background:color-mix(in srgb,color-mix(in srgb," + s + " 88%,#000) 90%,transparent);"
            + "color:" + pressed + ";}"
            + ".panel{--rim:linear-gradient(188deg,#fff 11.9%,color-mix(in srgb," + p + " 63%,transparent) 49.1%,rgba(255,255,255,.95) 86.4%);}"
            + ".sb-glare{--rim:linear-gradient(86deg,#fff 13.6%,color-mix(in srgb," + p + " 70%,transparent) 50%,#fff 86.4%);}"
            + ".table-panel .pg.active{border-color:" + light + ";}"
            + ".table-panel .pager>a.pg.active:not(:first-child):not(:last-child),.table-panel .pager>a.pg.active:not(:first-child):not(:last-child):hover{"
            + "background:linear-gradient(" + p + "," + p + ") padding-box,linear-gradient(136deg," + light + " 1%,var(--olive) 55.4%," + lighter + " 100%) border-box;}"
            + ".notice-list .notice.unread{background:linear-gradient(rgba(var(--accent-rgb),.05),rgba(var(--accent-rgb),.05)),rgba(255,255,255,.6);}"
            + ".notice-panel .notice-row.unread{background:linear-gradient(rgba(var(--accent-rgb),.06),rgba(var(--accent-rgb),.06)),rgba(255,255,255,.42);}";
    }

    /**
     * SVG filter #theme-tint for the Figma stripes (sage on light), or "" with the Figma palette. Each pixel keeps its
     * brightness and its alpha and takes the hue of the main color: dark tones go to the main color, mid tones to the
     * main color mixed with white, light tones stay near white. Being a filter (not a mask) it also works under the
     * liquid-glass filter of the sidebar.
     */
    public static String svg() {
        VisualConfig v = current();
        if (sameColors(v, DEFAULT)) return "";
        int[] c = rgb(v.colorPrincipal());
        StringBuilder funcs = new StringBuilder();
        String[] channel = {"R", "G", "B"};
        for (int i = 0; i < 3; i++) {
            double dark = c[i] / 255.0;
            double mid = dark + (1 - dark) * 0.5;
            funcs.append("<feFunc").append(channel[i]).append(" type=\"table\" tableValues=\"")
                .append(n(dark)).append(' ').append(n(dark)).append(' ').append(n(mid)).append(" 1\"/>");
        }
        return "<svg class=\"svg-defs\" width=\"0\" height=\"0\" aria-hidden=\"true\" focusable=\"false\">"
            + "<filter id=\"theme-tint\" color-interpolation-filters=\"sRGB\">"
            + "<feColorMatrix type=\"matrix\" values=\".2126 .7152 .0722 0 0 .2126 .7152 .0722 0 0 .2126 .7152 .0722 0 0 0 0 0 1 0\"/>"
            + "<feComponentTransfer>" + funcs + "</feComponentTransfer></filter>"
            // #theme-hero: the green stripes of the hero (where green clearly beats red) take the main color; every
            // other pixel (statue, building, sky) is left exactly as it is
            + "<filter id=\"theme-hero\" x=\"0\" y=\"0\" width=\"1\" height=\"1\" color-interpolation-filters=\"sRGB\">"
            + "<feColorMatrix in=\"SourceGraphic\" type=\"matrix\" values=\"" + heroMatrix(v.colorPrincipal()) + "\" result=\"recolored\"/>"
            + "<feColorMatrix in=\"SourceGraphic\" type=\"matrix\" values=\"0 0 0 0 0 0 0 0 0 0 0 0 0 0 0 -25 25 0 0 -0.12\" result=\"green\"/>"
            + "<feComposite in=\"recolored\" in2=\"green\" operator=\"in\" result=\"stripes\"/>"
            + "<feMerge><feMergeNode in=\"SourceGraphic\"/><feMergeNode in=\"stripes\"/></feMerge></filter></svg>";
    }

    /** Green of the stripes painted in fondo-hero.png (Figma). */
    private static final double[] HERO_GREEN = {52 / 255.0, 95 / 255.0, 71 / 255.0};

    /**
     * Color matrix (hue-rotate then saturate, as the Filter Effects spec defines them) that turns the green of the hero
     * stripes into the main color with the lightness of the picture; the pair is searched over the whole range.
     */
    static String heroMatrix(String main) {
        int[] c = rgb(main);
        double[] hsl = hsl(c[0] / 255.0, c[1] / 255.0, c[2] / 255.0);
        double[] ref = hsl(HERO_GREEN[0], HERO_GREEN[1], HERO_GREEN[2]);
        double[] target = rgbOf(hsl[0], hsl[1], ref[2]);
        int bestAngle = 0;
        double bestSat = 1, bestErr = Double.MAX_VALUE;
        // black, white or gray main color: the stripe becomes plain gray (saturate 0), no search needed
        int searchUpTo = hsl[1] < 0.08 ? 0 : 360;
        if (searchUpTo == 0) bestSat = 0;
        for (int angle = 0; angle < searchUpTo; angle++) {
            double[] rotated = apply(hueRotate(angle), HERO_GREEN);
            for (int k = 0; k <= 60; k++) {
                double sat = k / 20.0;
                double[] out = apply(saturate(sat), rotated);
                double err = sq(out[0] - target[0]) + sq(out[1] - target[1]) + sq(out[2] - target[2]);
                if (err < bestErr) {
                    bestErr = err;
                    bestAngle = angle;
                    bestSat = sat;
                }
            }
        }
        double[][] h = hueRotate(bestAngle), sm = saturate(bestSat);
        StringBuilder values = new StringBuilder();
        for (int i = 0; i < 3; i++) {
            for (int j = 0; j < 3; j++) {
                double cell = sm[i][0] * h[0][j] + sm[i][1] * h[1][j] + sm[i][2] * h[2][j];
                values.append(n(cell)).append(' ');
            }
            values.append("0 0 ");
        }
        return values.append("0 0 0 1 0").toString();
    }

    private static double[][] hueRotate(double degrees) {
        double a = Math.toRadians(degrees), cos = Math.cos(a), sin = Math.sin(a);
        return new double[][]{
            {0.213 + cos * 0.787 - sin * 0.213, 0.715 - cos * 0.715 - sin * 0.715, 0.072 - cos * 0.072 + sin * 0.928},
            {0.213 - cos * 0.213 + sin * 0.143, 0.715 + cos * 0.285 + sin * 0.140, 0.072 - cos * 0.072 - sin * 0.283},
            {0.213 - cos * 0.213 - sin * 0.787, 0.715 - cos * 0.715 + sin * 0.715, 0.072 + cos * 0.928 + sin * 0.072}};
    }

    private static double[][] saturate(double s) {
        return new double[][]{
            {0.213 + 0.787 * s, 0.715 - 0.715 * s, 0.072 - 0.072 * s},
            {0.213 - 0.213 * s, 0.715 + 0.285 * s, 0.072 - 0.072 * s},
            {0.213 - 0.213 * s, 0.715 - 0.715 * s, 0.072 + 0.928 * s}};
    }

    private static double[] apply(double[][] m, double[] v) {
        double[] out = new double[3];
        for (int i = 0; i < 3; i++) {
            out[i] = Math.max(0, Math.min(1, m[i][0] * v[0] + m[i][1] * v[1] + m[i][2] * v[2]));
        }
        return out;
    }

    private static double sq(double v) {
        return v * v;
    }

    /** RGB (0..1) to {hue 0..360, saturation, lightness}. */
    private static double[] hsl(double r, double g, double b) {
        double max = Math.max(r, Math.max(g, b)), min = Math.min(r, Math.min(g, b)), l = (max + min) / 2, d = max - min;
        if (d == 0) return new double[]{0, 0, l};
        double s = l > 0.5 ? d / (2 - max - min) : d / (max + min);
        double h = max == r ? (g - b) / d + (g < b ? 6 : 0) : max == g ? (b - r) / d + 2 : (r - g) / d + 4;
        return new double[]{h * 60, s, l};
    }

    private static double[] rgbOf(double h, double s, double l) {
        double q = l < 0.5 ? l * (1 + s) : l + s - l * s, p = 2 * l - q, hk = h / 360;
        return new double[]{hue(p, q, hk + 1 / 3.0), hue(p, q, hk), hue(p, q, hk - 1 / 3.0)};
    }

    private static double hue(double p, double q, double t) {
        if (t < 0) t += 1;
        if (t > 1) t -= 1;
        if (t < 1 / 6.0) return p + (q - p) * 6 * t;
        if (t < 1 / 2.0) return q;
        if (t < 2 / 3.0) return p + (q - p) * (2 / 3.0 - t) * 6;
        return p;
    }

    private static String n(double value) {
        return String.format(java.util.Locale.ROOT, "%.3f", value);
    }

    /** Mid tone between the main and the secondary color, as "r,g,b" (the translucent tint of the panel headers). */
    private static String accentRgb(String main, String second) {
        int[] a = rgb(main), b = rgb(second);
        return ((a[0] + b[0]) / 2) + "," + ((a[1] + b[1]) / 2) + "," + ((a[2] + b[2]) / 2);
    }

    /**
     * The other green-gray tints of Figma used in styles.css as rgba(var(--g-R-G-B, R,G,B), alpha). Each keeps its
     * lightness: dark ones are taken from the main color, light ones from the secondary color.
     */
    private static final int[][] FIGMA_TINTS = {{240,241,235}, {35,45,31}, {246,247,242}, {226,230,220}, {244,245,240}, {236,239,232}, {199,209,191}, {215,223,208}, {58,82,53}, {227,233,223}, {238,240,235}, {236,240,232}, {219,224,215}, {190,196,186}, {180,188,176}, {220,221,208}, {236,238,233}};
    private static final int[] FIGMA_MAIN = {46, 59, 43}, FIGMA_SECOND = {219, 227, 214};

    private static String figmaTints(String main, String second) {
        int[] p = rgb(main), s = rgb(second);
        StringBuilder css = new StringBuilder();
        for (int[] t : FIGMA_TINTS) {
            double light = (t[0] + t[1] + t[2]) / 3.0;
            boolean dark = light < 128;
            int[] base = dark ? p : s;
            int[] figma = dark ? FIGMA_MAIN : FIGMA_SECOND;
            double ref = (figma[0] + figma[1] + figma[2]) / 3.0;
            css.append("--g-").append(t[0]).append('-').append(t[1]).append('-').append(t[2]).append(':');
            for (int i = 0; i < 3; i++) {
                double v = light >= ref ? base[i] + (255 - base[i]) * (light - ref) / (255 - ref)
                    : base[i] * light / ref;
                css.append(i > 0 ? "," : "").append(Math.round(Math.max(0, Math.min(255, v))));
            }
            css.append(';');
        }
        return css.toString();
    }

    /** "r,g,b" of the color mixed with that share of white. */
    private static String triplet(String hex, double white) {
        int[] c = rgb(hex);
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < 3; i++) {
            if (i > 0) out.append(',');
            out.append(Math.round(c[i] + (255 - c[i]) * white));
        }
        return out.toString();
    }

    private static int[] rgb(String hex) {
        int v = Integer.parseInt(hex.substring(1), 16);
        return new int[]{(v >> 16) & 255, (v >> 8) & 255, v & 255};
    }

    private static String pick(Map<String, String> colors, String key) {
        String v = colors.get(key);
        if (v == null || !COLOR.matcher(v.trim()).matches()) {
            throw new BusinessException("El color «" + key + "» debe tener la forma #RRGGBB.");
        }
        return v.trim().toUpperCase();
    }

    private static boolean valid(VisualConfig v) {
        for (String c : asMap(v).values()) if (c == null || !COLOR.matcher(c).matches()) return false;
        return true;
    }

    private static boolean sameColors(VisualConfig a, VisualConfig b) {
        return asMap(a).toString().equalsIgnoreCase(asMap(b).toString());
    }
}
