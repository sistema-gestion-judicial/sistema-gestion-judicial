package mx.edu.utez.judicial.peritos.service;

import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

public final class TemporaryPassword {

    public static final int LENGTH = 12;

    private static final String LETTERS = "abcdefghijkmnopqrstuvwxyzABCDEFGHJKLMNPQRSTUVWXYZ";
    private static final String DIGITS = "23456789";
    private static final SecureRandom RANDOM = new SecureRandom();

    private TemporaryPassword() {
    }

    public static String generate() {
        return generate(RANDOM);
    }

    static String generate(Random random) {
        List<Character> characters = new ArrayList<>();
        characters.add(pick(LETTERS, random));
        characters.add(pick(DIGITS, random));
        String all = LETTERS + DIGITS;
        while (characters.size() < LENGTH) {
            characters.add(pick(all, random));
        }
        Collections.shuffle(characters, random);
        StringBuilder password = new StringBuilder(LENGTH);
        characters.forEach(password::append);
        return password.toString();
    }

    private static char pick(String alphabet, Random random) {
        return alphabet.charAt(random.nextInt(alphabet.length()));
    }
}
