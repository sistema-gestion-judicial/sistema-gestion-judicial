package mx.edu.utez.judicial.peritos.dao;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.List;
import mx.edu.utez.judicial.peritos.model.CertificationStatus;
import mx.edu.utez.judicial.peritos.model.Expert;
import mx.edu.utez.judicial.peritos.model.Subject;
import mx.edu.utez.judicial.peritos.model.UserAccount;
import org.junit.jupiter.api.Test;

class InMemoryUserDaoTest {

    private final InMemoryExpertDao experts = new InMemoryExpertDao();

    @Test
    void anExpertGetsAnAccountThatFollowsTheExpertStatus() {
        long id = experts.insert(expert("luis@peritos.mx"), "hash");

        UserAccount account = experts.accounts().findByEmail("LUIS@peritos.mx").orElseThrow();
        assertEquals(id, account.user().getExpertId());
        assertTrue(account.user().isMustChangePassword());
        assertTrue(account.active());

        experts.changeStatus(id, false, "Baja");
        assertFalse(experts.accounts().findByEmail("luis@peritos.mx").orElseThrow().active());
    }

    @Test
    void editingTheExpertMovesTheAccountEmail() {
        long id = experts.insert(expert("luis@peritos.mx"), "hash");

        experts.update(expert("luis.ortiz@peritos.mx").withId(id));

        assertTrue(experts.accounts().findByEmail("luis.ortiz@peritos.mx").isPresent());
        assertFalse(experts.accounts().emailTaken("luis.ortiz@peritos.mx", id));
        assertTrue(experts.accounts().emailTaken("luis.ortiz@peritos.mx", null));
    }

    private static Expert expert(String email) {
        return new Expert(null, "Luis", "Ortiz", email, "+52 7771234567", "1234567", "Contabilidad",
            List.of(Subject.CIV), CertificationStatus.VALID, LocalDate.now().plusYears(1), true);
    }
}
