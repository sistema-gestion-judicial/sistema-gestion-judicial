package mx.edu.utez.judicial.peritos.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import mx.edu.utez.judicial.peritos.dao.InMemoryExpertDao;
import mx.edu.utez.judicial.peritos.dao.SpecialtyCatalog;
import mx.edu.utez.judicial.peritos.model.UserAccount;
import mx.edu.utez.judicial.peritos.model.UserRole;
import org.junit.jupiter.api.Test;

class ExpertAccountTest {

    private final InMemoryExpertDao experts = new InMemoryExpertDao();
    private final ExpertService service = new ExpertService(experts, experts.accounts(), SpecialtyCatalog.getInstance());

    @Test
    void registeringAnExpertCreatesItsAccountWithATemporaryPassword() {
        ExpertService.Saving saving = service.register(ExpertServiceTest.form("ana@peritos.mx", "1"));

        UserAccount account = experts.accounts().findByEmail("ana@peritos.mx").orElseThrow();
        assertEquals(UserRole.EXPERT, account.user().getRole());
        assertTrue(account.user().isMustChangePassword());
        assertTrue(PasswordHasher.matches(saving.temporaryPassword(), account.passwordHash()));
    }

    @Test
    void anExpertCannotUseTheEmailOfTheAdministrator() {
        experts.accounts().insert("Laura", "Méndez", "laura@peritos.mx", UserRole.ADMIN, null, "hash", false);

        ExpertService.Saving saving = service.register(ExpertServiceTest.form("laura@peritos.mx", "1"));

        assertFalse(saving.isSaved());
        assertEquals(ExpertService.EMAIL_TAKEN, saving.errors().get("email"));
    }

    @Test
    void anExpertWithoutAccountGetsOneWithATemporaryPassword() {
        long id = experts.insert(ExpertServiceTest.form("luis@peritos.mx", "2").toExpert(null, true));

        String password = service.issueTemporaryPassword(id);

        UserAccount account = experts.accounts().findByEmail("luis@peritos.mx").orElseThrow();
        assertTrue(account.user().isMustChangePassword());
        assertTrue(PasswordHasher.matches(password, account.passwordHash()));
    }

    @Test
    void aNewTemporaryPasswordReplacesTheOldOne() {
        ExpertService.Saving saving = service.register(ExpertServiceTest.form("ana@peritos.mx", "1"));
        UserAccount before = experts.accounts().findByEmail("ana@peritos.mx").orElseThrow();
        experts.accounts().updatePassword(before.user().getId(), PasswordHasher.hash("Propia2026"), false);

        String password = service.issueTemporaryPassword(saving.expert().getId());

        UserAccount after = experts.accounts().findByEmail("ana@peritos.mx").orElseThrow();
        assertEquals(before.user().getId(), after.user().getId());
        assertTrue(after.user().isMustChangePassword());
        assertTrue(PasswordHasher.matches(password, after.passwordHash()));
        assertFalse(PasswordHasher.matches("Propia2026", after.passwordHash()));
    }
}
