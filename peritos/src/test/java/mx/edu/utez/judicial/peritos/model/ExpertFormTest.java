package mx.edu.utez.judicial.peritos.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class ExpertFormTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 12, 2);

    @Test
    void anEmptyFormMissesTheSixRequiredFields() {
        Map<String, String> errors = new ExpertForm().validate();

        assertEquals(List.of("firstName", "lastName", "email", "professionalLicense", "specialty", "subjects"),
            List.copyOf(errors.keySet()));
        assertEquals(6, ExpertForm.missingCount(errors));
    }

    @Test
    void aCompleteFormHasNoErrors() {
        assertTrue(validForm().validate().isEmpty());
    }

    @Test
    void cleansTheTypedValues() {
        ExpertForm form = validForm();
        form.setFirstName("  Ana   Maria ");
        form.setEmail(" ANA@Peritos.MX ");
        form.setPhone("777-123 4567");
        form.setSubjects(List.of("civ", " fam ", "CIV", ""));

        assertEquals("Ana Maria", form.getFirstName());
        assertEquals("ana@peritos.mx", form.getEmail());
        assertEquals("7771234567", form.getPhone());
        assertEquals(List.of("CIV", "FAM"), form.getSubjects());
    }

    @Test
    void namesAcceptOnlyLetters() {
        ExpertForm form = validForm();
        form.setFirstName("Ana2");
        form.setLastName("L\u00f3pez Nu\u00f1ez");

        assertEquals(Map.of("firstName", ExpertForm.ONLY_LETTERS), form.validate());
    }

    @Test
    void phoneAndLicenseAcceptOnlyDigits() {
        ExpertForm form = validForm();
        form.setPhone("777abc4567");
        form.setProfessionalLicense("12A45");

        assertEquals(Map.of("phone", ExpertForm.ONLY_DIGITS, "professionalLicense", ExpertForm.ONLY_DIGITS),
            form.validate());
    }

    @Test
    void thePhoneHasAtMostTenDigits() {
        ExpertForm form = validForm();
        form.setPhone("77712345");
        assertTrue(form.validate().isEmpty());

        form.setPhone("77712345678");
        assertEquals(Map.of("phone", ExpertForm.PHONE_LENGTH), form.validate());
    }

    @Test
    void thePhoneKeepsItsCountryCode() {
        ExpertForm form = validForm();
        form.setPhoneCountry("+1");

        Expert expert = form.toExpert(1L, true, TODAY);
        assertEquals("+1 7771234567", expert.getPhone());
        ExpertForm again = ExpertForm.of(expert);
        assertEquals("+1", again.getPhoneCountry());
        assertEquals("7771234567", again.getPhone());
    }

    @Test
    void rejectsAnUnknownCountryCode() {
        ExpertForm form = validForm();
        form.setPhoneCountry("+999");

        assertEquals(Map.of("phone", ExpertForm.INVALID_OPTION), form.validate());
    }

    @Test
    void namesAndEmailHaveAtMostFiftyCharacters() {
        ExpertForm form = validForm();
        form.setFirstName("a".repeat(51));
        form.setEmail("a".repeat(40) + "@peritos.mx");

        assertEquals(List.of("firstName", "email"), List.copyOf(form.validate().keySet()));
    }

    @Test
    void theLicenseHasAtMostTenDigits() {
        ExpertForm form = validForm();
        form.setProfessionalLicense("12345678901");

        assertEquals(List.of("professionalLicense"), List.copyOf(form.validate().keySet()));
    }

    @Test
    void rejectsAnInvalidEmail() {
        ExpertForm form = validForm();
        form.setEmail("ana.peritos.mx");

        assertEquals(Map.of("email", ExpertForm.INVALID_EMAIL), form.validate());
    }

    @Test
    void rejectsUnknownSubjectsAndDates() {
        ExpertForm form = validForm();
        form.setSubjects(List.of("CIV", "LAB"));
        form.setCertificationExpiry("31/02/2027");

        assertEquals(Map.of("subjects", ExpertForm.INVALID_OPTION,
            "certificationExpiry", ExpertForm.INVALID_DATE), form.validate());
    }

    @Test
    void theCertificationStateComesFromItsDate() {
        assertEquals(CertificationStatus.VALID, ExpertForm.statusOf(TODAY, TODAY));
        assertEquals(CertificationStatus.VALID, ExpertForm.statusOf(TODAY.plusDays(1), TODAY));
        assertEquals(CertificationStatus.EXPIRED, ExpertForm.statusOf(TODAY.minusDays(1), TODAY));
        assertNull(ExpertForm.statusOf(null, TODAY));
    }

    @Test
    void buildsTheExpertWithOptionalFieldsEmpty() {
        ExpertForm form = validForm();
        form.setPhone("");
        form.setCertificationExpiry("");

        Expert expert = form.toExpert(null, true, TODAY);
        assertNull(expert.getPhone());
        assertNull(expert.getCertificationStatus());
        assertNull(expert.getCertificationExpiry());
        assertEquals(List.of(Subject.CIV, Subject.FAM), expert.getSubjects());
    }

    @Test
    void startsWithTheValuesOfAnExpert() {
        Expert expert = validForm().toExpert(7L, true, TODAY);

        ExpertForm form = ExpertForm.of(expert);
        assertEquals(CertificationStatus.VALID, expert.getCertificationStatus());
        assertEquals("2027-01-31", form.getCertificationExpiry());
        assertEquals(List.of("CIV", "FAM"), form.getSubjects());
    }

    private static ExpertForm validForm() {
        ExpertForm form = new ExpertForm();
        form.setFirstName("Ana");
        form.setLastName("Lopez Ruiz");
        form.setEmail("ana@peritos.mx");
        form.setPhone("7771234567");
        form.setProfessionalLicense("1234567");
        form.setSpecialty("Contabilidad");
        form.setSubjects(List.of("CIV", "FAM"));
        form.setCertificationExpiry(LocalDate.of(2027, 1, 31).toString());
        return form;
    }
}
