package mx.edu.utez.judicial.tocas.model;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import mx.edu.utez.judicial.tocas.service.AppClock;
import org.junit.jupiter.api.Test;

class HearingTest {

    @Test
    void theRecordOpensOnTheScheduledDay() {
        Hearing h = new Hearing();
        h.setDate(AppClock.today().plusDays(1));
        assertTrue(h.isBeforeItsDay(), "tomorrow's hearing cannot be recorded yet");

        h.setDate(AppClock.today());
        assertFalse(h.isBeforeItsDay(), "a hearing is recorded on its day");

        h.setDate(AppClock.today().minusDays(3));
        assertFalse(h.isBeforeItsDay(), "an overdue hearing can still be recorded");
    }
}
