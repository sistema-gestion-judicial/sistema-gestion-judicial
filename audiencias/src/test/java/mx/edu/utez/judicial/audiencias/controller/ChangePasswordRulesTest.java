package mx.edu.utez.judicial.audiencias.controller;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;

class ChangePasswordRulesTest {

    @Test
    void asksForTenCharactersWithLettersAndNumbersTypedTwice() {
        assertNotNull(ChangePasswordServlet.problem("corta1", "corta1"));
        assertNotNull(ChangePasswordServlet.problem("sinnumerosaqui", "sinnumerosaqui"));
        assertNotNull(ChangePasswordServlet.problem("Audiencias2026", "Audiencias2027"));
        assertNull(ChangePasswordServlet.problem("Audiencias2026", "Audiencias2026"));
    }
}
