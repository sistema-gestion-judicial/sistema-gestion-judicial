package mx.edu.utez.judicial.oficialia.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class RulingFormTest {

    @Test
    void theObservationsAreOptionalUpToTheirLimitForEitherDecision() {
        RulingForm form = new RulingForm();
        form.setDecision("ADMISSIBLE");
        assertTrue(form.validate().isEmpty());
        assertNull(form.observationsOrNull());

        form.setObservations("  Se recibió el original en ventanilla  ");
        assertEquals("Se recibió el original en ventanilla", form.observationsOrNull());

        form.setObservations("o".repeat(RulingForm.MAX_OBSERVATIONS_LENGTH + 1));
        assertEquals("Las observaciones no pueden pasar de 500 caracteres.", form.validate().get("observations"));
    }

    @Test
    void anInadmissibleRulingStillNeedsItsReason() {
        RulingForm form = new RulingForm();
        form.setDecision("INADMISSIBLE");
        form.setObservations("Sin observaciones adicionales");

        assertTrue(form.validate().containsKey("reason"));
    }
}
