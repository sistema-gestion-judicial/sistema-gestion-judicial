package mx.edu.utez.judicial.peritos.service;

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import mx.edu.utez.judicial.peritos.dao.DuplicateExpertException;
import mx.edu.utez.judicial.peritos.dao.ExpertDao;
import mx.edu.utez.judicial.peritos.dao.InMemoryUserDao;
import mx.edu.utez.judicial.peritos.dao.PeritosDaos;
import mx.edu.utez.judicial.peritos.dao.SpecialtyCatalog;
import mx.edu.utez.judicial.peritos.dao.UserDao;
import mx.edu.utez.judicial.peritos.exception.NotFoundException;
import mx.edu.utez.judicial.peritos.model.Expert;
import mx.edu.utez.judicial.peritos.model.ExpertForm;
import mx.edu.utez.judicial.peritos.model.ExpertSummary;
import mx.edu.utez.judicial.peritos.model.ResultPage;
import mx.edu.utez.judicial.peritos.util.SearchText;

public class ExpertService {

    public static final int PAGE_SIZE = 5;
    public static final int MAX_REASON_LENGTH = 500;

    static final String UNKNOWN_SPECIALTY = "Elija una especialidad de la lista.";
    static final String EMAIL_TAKEN = "Ya existe un perito con este correo electrónico.";
    static final String LICENSE_TAKEN = "Ya existe un perito con esta cédula profesional.";

    private final ExpertDao expertDao;
    private final UserDao userDao;
    private final SpecialtyCatalog specialties;

    public ExpertService() {
        this(PeritosDaos.experts(), PeritosDaos.users(), SpecialtyCatalog.getInstance());
    }

    public ExpertService(ExpertDao expertDao, SpecialtyCatalog specialties) {
        this(expertDao, new InMemoryUserDao(), specialties);
    }

    public ExpertService(ExpertDao expertDao, UserDao userDao, SpecialtyCatalog specialties) {
        this.expertDao = expertDao;
        this.userDao = userDao;
        this.specialties = specialties;
    }

    public record Saving(Expert expert, Map<String, String> errors, String temporaryPassword) {

        public Saving {
            errors = errors == null ? Map.of() : Map.copyOf(errors);
        }

        static Saving saved(Expert expert) {
            return new Saving(expert, Map.of(), null);
        }

        static Saving registered(Expert expert, String temporaryPassword) {
            return new Saving(expert, Map.of(), temporaryPassword);
        }

        static Saving rejected(Map<String, String> errors) {
            return new Saving(null, errors, null);
        }

        public boolean isSaved() {
            return expert != null;
        }
    }

    public Map<String, String> validate(ExpertForm form, Long ownId) {
        Map<String, String> errors = new LinkedHashMap<>(form.validate());
        if (!errors.containsKey("specialty") && !specialties.exists(form.getSpecialty())) {
            errors.put("specialty", UNKNOWN_SPECIALTY);
        }
        List<Expert> others = expertDao.findAll().stream()
            .filter(expert -> !expert.getId().equals(ownId))
            .toList();
        if (!errors.containsKey("email")
                && (others.stream().anyMatch(expert -> expert.getEmail().equalsIgnoreCase(form.getEmail()))
                    || userDao.emailTaken(form.getEmail(), ownId))) {
            errors.put("email", EMAIL_TAKEN);
        }
        if (!errors.containsKey("professionalLicense") && others.stream()
                .anyMatch(expert -> expert.getProfessionalLicense().equals(form.getProfessionalLicense()))) {
            errors.put("professionalLicense", LICENSE_TAKEN);
        }
        return errors;
    }

    public Saving register(ExpertForm form) {
        Map<String, String> errors = validate(form, null);
        if (!errors.isEmpty()) {
            return Saving.rejected(errors);
        }
        Expert expert = form.toExpert(null, true);
        String temporaryPassword = TemporaryPassword.generate();
        try {
            long id = expertDao.insert(expert, PasswordHasher.hash(temporaryPassword));
            return Saving.registered(expert.withId(id), temporaryPassword);
        } catch (DuplicateExpertException e) {
            return Saving.rejected(duplicateError(e));
        }
    }

    public ResultPage<Expert> search(String text, String subjectCode, Boolean active, int page) {
        String key = SearchText.key(text);
        List<Expert> matches = expertDao.findAll().stream()
            .filter(expert -> active == null || expert.isActive() == active)
            .filter(expert -> subjectCode == null || subjectCode.isEmpty()
                || expert.getSubjects().stream().anyMatch(subject -> subject.name().equals(subjectCode)))
            .filter(expert -> key.isEmpty()
                || SearchText.key(expert.getFullName()).contains(key)
                || SearchText.key(expert.getSubjectsText()).contains(key))
            .toList();
        return ResultPage.of(matches, page, PAGE_SIZE);
    }

    public ExpertSummary summary() {
        return ExpertSummary.of(expertDao.findAll(), LocalDate.now());
    }

    public Expert get(long id) {
        return expertDao.findById(id)
            .orElseThrow(() -> new NotFoundException("El perito que busca no existe."));
    }

    public String issueTemporaryPassword(long id) {
        Expert expert = get(id);
        String temporaryPassword = TemporaryPassword.generate();
        expertDao.issueAccountPassword(expert, PasswordHasher.hash(temporaryPassword));
        return temporaryPassword;
    }

    public Saving update(long id, ExpertForm form) {
        Expert current = get(id);
        Map<String, String> errors = validate(form, id);
        if (!errors.isEmpty()) {
            return Saving.rejected(errors);
        }
        Expert expert = form.toExpert(id, current.isActive());
        try {
            expertDao.update(expert);
            return Saving.saved(expert);
        } catch (DuplicateExpertException e) {
            return Saving.rejected(duplicateError(e));
        }
    }

    public Map<String, String> changeStatus(long id, boolean active, String reason) {
        get(id);
        String cleanReason = reason == null ? "" : reason.trim();
        if (cleanReason.isEmpty()) {
            return Map.of("reason", ExpertForm.REQUIRED);
        }
        if (cleanReason.length() > MAX_REASON_LENGTH) {
            return Map.of("reason", "Use como máximo " + MAX_REASON_LENGTH + " caracteres.");
        }
        expertDao.changeStatus(id, active, cleanReason);
        return Map.of();
    }

    static Map<String, String> duplicateError(DuplicateExpertException e) {
        return e.getField() == DuplicateExpertException.Field.EMAIL
            ? Map.of("email", EMAIL_TAKEN)
            : Map.of("professionalLicense", LICENSE_TAKEN);
    }
}
