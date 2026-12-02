package mx.edu.utez.judicial.peritos.dao;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.List;
import mx.edu.utez.judicial.peritos.model.CertificationStatus;
import mx.edu.utez.judicial.peritos.model.Expert;
import mx.edu.utez.judicial.peritos.model.Subject;
import org.junit.jupiter.api.Test;

class InMemoryExpertDaoTest {

    private final InMemoryExpertDao dao = new InMemoryExpertDao();

    @Test
    void insertGivesAnIdAndFindsTheExpert() {
        long id = dao.insert(expert("Ana", "Lopez", "ana@peritos.mx", "1234567"));

        Expert saved = dao.findById(id).orElseThrow();
        assertEquals("Ana Lopez", saved.getFullName());
        assertEquals(List.of(Subject.CIV, Subject.FAM), saved.getSubjects());
    }

    @Test
    void findAllIsOrderedByLastNameAndFirstName() {
        dao.insert(expert("Luis", "Perez", "luis@peritos.mx", "1"));
        dao.insert(expert("Ana", "Lopez", "ana@peritos.mx", "2"));
        dao.insert(expert("Elena", "Lopez", "elena@peritos.mx", "3"));

        assertEquals(List.of("Ana Lopez", "Elena Lopez", "Luis Perez"),
            dao.findAll().stream().map(Expert::getFullName).toList());
    }

    @Test
    void rejectsARepeatedEmailIgnoringCase() {
        dao.insert(expert("Ana", "Lopez", "ana@peritos.mx", "1"));

        DuplicateExpertException error = assertThrows(DuplicateExpertException.class,
            () -> dao.insert(expert("Ana", "Ruiz", "ANA@peritos.mx", "2")));
        assertEquals(DuplicateExpertException.Field.EMAIL, error.getField());
    }

    @Test
    void rejectsARepeatedProfessionalLicense() {
        dao.insert(expert("Ana", "Lopez", "ana@peritos.mx", "1234567"));

        DuplicateExpertException error = assertThrows(DuplicateExpertException.class,
            () -> dao.insert(expert("Luis", "Perez", "luis@peritos.mx", "1234567")));
        assertEquals(DuplicateExpertException.Field.PROFESSIONAL_LICENSE, error.getField());
    }

    @Test
    void unknownIdIsEmpty() {
        assertTrue(dao.findById(99).isEmpty());
    }

    private static Expert expert(String firstName, String lastName, String email, String license) {
        return new Expert(null, firstName, lastName, email, null, license, "Contabilidad",
            List.of(Subject.CIV, Subject.FAM), CertificationStatus.VALID, LocalDate.of(2027, 1, 31), true);
    }
}
