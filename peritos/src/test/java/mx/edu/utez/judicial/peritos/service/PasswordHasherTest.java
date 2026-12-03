package mx.edu.utez.judicial.peritos.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Random;
import org.junit.jupiter.api.Test;

class PasswordHasherTest {

    @Test
    void matchesOnlyTheSamePassword() {
        String stored = PasswordHasher.hash("Peritos2026");

        assertTrue(PasswordHasher.matches("Peritos2026", stored));
        assertFalse(PasswordHasher.matches("peritos2026", stored));
    }

    @Test
    void usesANewSaltEveryTime() {
        assertNotEquals(PasswordHasher.hash("Peritos2026"), PasswordHasher.hash("Peritos2026"));
    }

    @Test
    void temporaryPasswordsHaveLettersAndNumbers() {
        String password = TemporaryPassword.generate(new Random(7));

        assertEquals(TemporaryPassword.LENGTH, password.length());
        assertTrue(password.chars().anyMatch(Character::isLetter));
        assertTrue(password.chars().anyMatch(Character::isDigit));
    }
}
