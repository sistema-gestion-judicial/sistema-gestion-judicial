package mx.edu.utez.judicial.peritos.model;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;

public class ExpertForm {

    public static final String REQUIRED = "Este campo es obligatorio.";
    public static final String INVALID_EMAIL = "Escriba un correo electrónico válido.";
    public static final String INVALID_OPTION = "Elija una opción de la lista.";
    public static final String INVALID_DATE = "Escriba una fecha válida.";
    public static final String ONLY_LETTERS = "Use solo letras.";
    public static final String ONLY_DIGITS = "Use solo números.";
    public static final String PHONE_LENGTH = "Use como máximo 10 números.";

    public static final int MAX_NAME_LENGTH = 50;
    public static final int MAX_EMAIL_LENGTH = 50;
    public static final int MAX_PHONE_DIGITS = 10;
    public static final int MAX_LICENSE_LENGTH = 10;
    public static final String DEFAULT_PHONE_COUNTRY = PhoneCountry.MX.getDialCode();
    public static final int MAX_SPECIALTY_LENGTH = 150;

    private static final Pattern EMAIL = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");
    private static final Pattern LETTERS = Pattern.compile("^[\\p{L} ]+$");
    private static final Pattern DIGITS = Pattern.compile("^[0-9]+$");

    private String firstName = "";
    private String lastName = "";
    private String email = "";
    private String phoneCountry = DEFAULT_PHONE_COUNTRY;
    private String phone = "";
    private String professionalLicense = "";
    private String specialty = "";
    private List<String> subjects = List.of();
    private String certificationExpiry = "";

    public static ExpertForm of(Expert expert) {
        ExpertForm form = new ExpertForm();
        form.setFirstName(expert.getFirstName());
        form.setLastName(expert.getLastName());
        form.setEmail(expert.getEmail());
        String stored = expert.getPhone() == null ? "" : expert.getPhone();
        int space = stored.indexOf(' ');
        if (stored.startsWith("+") && space > 0) {
            form.setPhoneCountry(stored.substring(0, space));
            form.setPhone(stored.substring(space + 1));
        } else {
            form.setPhone(stored);
        }
        form.setProfessionalLicense(expert.getProfessionalLicense());
        form.setSpecialty(expert.getSpecialty());
        form.setSubjects(expert.getSubjects().stream().map(Subject::name).toList());
        form.setCertificationExpiry(expert.getCertificationExpiry() == null ? ""
            : expert.getCertificationExpiry().toString());
        return form;
    }

    public Map<String, String> validate() {
        Map<String, String> errors = new LinkedHashMap<>();
        required(errors, "firstName", firstName, MAX_NAME_LENGTH);
        onlyLetters(errors, "firstName", firstName);
        required(errors, "lastName", lastName, MAX_NAME_LENGTH);
        onlyLetters(errors, "lastName", lastName);
        required(errors, "email", email, MAX_EMAIL_LENGTH);
        if (!errors.containsKey("email") && !EMAIL.matcher(email).matches()) {
            errors.put("email", INVALID_EMAIL);
        }
        if (!phone.isEmpty()) {
            if (!DIGITS.matcher(phone).matches()) {
                errors.put("phone", ONLY_DIGITS);
            } else if (phone.length() > MAX_PHONE_DIGITS) {
                errors.put("phone", PHONE_LENGTH);
            } else if (!PhoneCountry.isKnown(phoneCountry)) {
                errors.put("phone", INVALID_OPTION);
            }
        }
        required(errors, "professionalLicense", professionalLicense, MAX_LICENSE_LENGTH);
        if (!errors.containsKey("professionalLicense") && !DIGITS.matcher(professionalLicense).matches()) {
            errors.put("professionalLicense", ONLY_DIGITS);
        }
        required(errors, "specialty", specialty, MAX_SPECIALTY_LENGTH);
        if (subjects.isEmpty()) {
            errors.put("subjects", REQUIRED);
        } else if (subjects.stream().anyMatch(code -> !isSubject(code))) {
            errors.put("subjects", INVALID_OPTION);
        }
        if (!certificationExpiry.isEmpty() && parseDate(certificationExpiry) == null) {
            errors.put("certificationExpiry", INVALID_DATE);
        }
        return errors;
    }

    public static long missingCount(Map<String, String> errors) {
        return errors.values().stream().filter(REQUIRED::equals).count();
    }

    public Expert toExpert(Long id, boolean active) {
        return toExpert(id, active, LocalDate.now());
    }

    public Expert toExpert(Long id, boolean active, LocalDate today) {
        LocalDate expiry = certificationExpiry.isEmpty() ? null : parseDate(certificationExpiry);
        String fullPhone = phone.isEmpty() ? null : phoneCountry + " " + phone;
        return new Expert(id, firstName, lastName, email, fullPhone, professionalLicense, specialty,
            subjects.stream().map(Subject::valueOf).toList(), statusOf(expiry, today), expiry, active);
    }

    public static CertificationStatus statusOf(LocalDate expiry, LocalDate today) {
        if (expiry == null) {
            return null;
        }
        return expiry.isBefore(today) ? CertificationStatus.EXPIRED : CertificationStatus.VALID;
    }

    public String getFirstName() {
        return firstName;
    }

    public void setFirstName(String firstName) {
        this.firstName = clean(firstName);
    }

    public String getLastName() {
        return lastName;
    }

    public void setLastName(String lastName) {
        this.lastName = clean(lastName);
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = clean(email).toLowerCase(Locale.ROOT);
    }

    public String getPhoneCountry() {
        return phoneCountry;
    }

    public void setPhoneCountry(String phoneCountry) {
        String value = clean(phoneCountry);
        this.phoneCountry = value.isEmpty() ? DEFAULT_PHONE_COUNTRY : value;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = clean(phone).replace(" ", "").replace("-", "");
    }

    public String getProfessionalLicense() {
        return professionalLicense;
    }

    public void setProfessionalLicense(String professionalLicense) {
        this.professionalLicense = clean(professionalLicense);
    }

    public String getSpecialty() {
        return specialty;
    }

    public void setSpecialty(String specialty) {
        this.specialty = clean(specialty);
    }

    public List<String> getSubjects() {
        return subjects;
    }

    public void setSubjects(List<String> subjects) {
        List<String> codes = new ArrayList<>();
        if (subjects != null) {
            for (String code : subjects) {
                String value = clean(code).toUpperCase(Locale.ROOT);
                if (!value.isEmpty() && !codes.contains(value)) {
                    codes.add(value);
                }
            }
        }
        this.subjects = List.copyOf(codes);
    }

    public String getCertificationExpiry() {
        return certificationExpiry;
    }

    public void setCertificationExpiry(String certificationExpiry) {
        this.certificationExpiry = clean(certificationExpiry);
    }

    private static void required(Map<String, String> errors, String field, String value, int maxLength) {
        if (value.isEmpty()) {
            errors.put(field, REQUIRED);
        } else if (value.length() > maxLength) {
            errors.put(field, tooLong(maxLength));
        }
    }

    private static void onlyLetters(Map<String, String> errors, String field, String value) {
        if (!errors.containsKey(field) && !LETTERS.matcher(value).matches()) {
            errors.put(field, ONLY_LETTERS);
        }
    }

    private static String tooLong(int maxLength) {
        return "Use como máximo " + maxLength + " caracteres.";
    }

    private static boolean isSubject(String code) {
        return Arrays.stream(Subject.values()).anyMatch(subject -> subject.name().equals(code));
    }

    private static LocalDate parseDate(String value) {
        try {
            return LocalDate.parse(value);
        } catch (DateTimeParseException e) {
            return null;
        }
    }

    private static String clean(String value) {
        return value == null ? "" : value.trim().replaceAll("\\s+", " ");
    }
}
