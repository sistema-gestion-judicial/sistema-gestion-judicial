package mx.edu.utez.judicial.peritos.model;

import java.time.LocalDate;
import java.util.List;

public class Expert {

    private final Long id;
    private final String firstName;
    private final String lastName;
    private final String email;
    private final String phone;
    private final String professionalLicense;
    private final String specialty;
    private final List<Subject> subjects;
    private final CertificationStatus certificationStatus;
    private final LocalDate certificationExpiry;
    private final boolean active;

    public Expert(Long id, String firstName, String lastName, String email, String phone,
                  String professionalLicense, String specialty, List<Subject> subjects,
                  CertificationStatus certificationStatus, LocalDate certificationExpiry, boolean active) {
        this.id = id;
        this.firstName = firstName;
        this.lastName = lastName;
        this.email = email;
        this.phone = phone;
        this.professionalLicense = professionalLicense;
        this.specialty = specialty;
        this.subjects = subjects == null ? List.of() : List.copyOf(subjects);
        this.certificationStatus = certificationStatus;
        this.certificationExpiry = certificationExpiry;
        this.active = active;
    }

    public Expert withId(Long newId) {
        return new Expert(newId, firstName, lastName, email, phone, professionalLicense, specialty, subjects,
            certificationStatus, certificationExpiry, active);
    }

    public Expert withActive(boolean newActive) {
        return new Expert(id, firstName, lastName, email, phone, professionalLicense, specialty, subjects,
            certificationStatus, certificationExpiry, newActive);
    }

    public Long getId() {
        return id;
    }

    public String getFirstName() {
        return firstName;
    }

    public String getLastName() {
        return lastName;
    }

    public String getFullName() {
        return firstName + " " + lastName;
    }

    public String getEmail() {
        return email;
    }

    public String getPhone() {
        return phone;
    }

    public String getProfessionalLicense() {
        return professionalLicense;
    }

    public String getSpecialty() {
        return specialty;
    }

    public List<Subject> getSubjects() {
        return subjects;
    }

    public String getSubjectsText() {
        return String.join(", ", subjects.stream().map(Subject::getLabel).toList());
    }

    public CertificationStatus getCertificationStatus() {
        return certificationStatus;
    }

    public LocalDate getCertificationExpiry() {
        return certificationExpiry;
    }

    public CertificationStatus getCurrentCertificationStatus() {
        return certificationStatusOn(LocalDate.now());
    }

    public CertificationStatus certificationStatusOn(LocalDate day) {
        if (certificationExpiry == null) {
            return null;
        }
        return certificationExpiry.isBefore(day) ? CertificationStatus.EXPIRED : CertificationStatus.VALID;
    }

    public boolean isActive() {
        return active;
    }
}
