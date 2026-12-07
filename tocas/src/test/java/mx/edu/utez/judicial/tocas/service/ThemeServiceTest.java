package mx.edu.utez.judicial.tocas.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class ThemeServiceTest {

    private static final double[] HERO_GREEN = {52 / 255.0, 95 / 255.0, 71 / 255.0};

    @Test
    void theHeroRecolorLeavesGraysAsTheyAre() {
        for (String color : new String[]{"#6D1A2A", "#1E4FA3", "#1B1B1B", "#E0A000"}) {
            double[][] m = matrix(ThemeService.heroMatrix(color));
            for (double gray : new double[]{0.1, 0.5, 0.9}) {
                double[] out = apply(m, new double[]{gray, gray, gray});
                for (double channel : out) {
                    assertEquals(gray, channel, 0.01, color + " changed the gray " + gray);
                }
            }
        }
    }

    @Test
    void theGreenStripeTakesTheHueOfTheMainColor() {
        double[] red = apply(matrix(ThemeService.heroMatrix("#6D1A2A")), HERO_GREEN);
        assertTrue(red[0] > red[1] + 0.1 && red[0] > red[2], "a guinda main color gives a reddish stripe");

        double[] blue = apply(matrix(ThemeService.heroMatrix("#1E4FA3")), HERO_GREEN);
        assertTrue(blue[2] > blue[0] + 0.1 && blue[2] > blue[1], "a blue main color gives a bluish stripe");

        double[] gray = apply(matrix(ThemeService.heroMatrix("#1B1B1B")), HERO_GREEN);
        assertEquals(gray[0], gray[1], 0.03, "a black main color gives a gray stripe");
        assertEquals(gray[1], gray[2], 0.03, "a black main color gives a gray stripe");
    }

    /** The 4×5 feColorMatrix values; only the 3×3 color part is used (no offsets, alpha untouched). */
    private static double[][] matrix(String values) {
        String[] v = values.trim().split("\s+");
        assertEquals(20, v.length);
        double[][] m = new double[3][3];
        for (int i = 0; i < 3; i++) {
            for (int j = 0; j < 3; j++) m[i][j] = Double.parseDouble(v[i * 5 + j]);
            assertEquals(0, Double.parseDouble(v[i * 5 + 4]), 1e-9);
        }
        return m;
    }

    private static double[] apply(double[][] m, double[] c) {
        double[] out = new double[3];
        for (int i = 0; i < 3; i++) {
            out[i] = Math.max(0, Math.min(1, m[i][0] * c[0] + m[i][1] * c[1] + m[i][2] * c[2]));
        }
        return out;
    }
}
