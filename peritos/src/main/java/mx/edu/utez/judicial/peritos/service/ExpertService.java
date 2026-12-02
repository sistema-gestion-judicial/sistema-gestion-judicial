package mx.edu.utez.judicial.peritos.service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import mx.edu.utez.judicial.peritos.dao.DuplicateExpertException;
import mx.edu.utez.judicial.peritos.dao.ExpertDao;
import mx.edu.utez.judicial.peritos.dao.PeritosDaos;
import mx.edu.utez.judicial.peritos.dao.SpecialtyCatalog;
import mx.edu.utez.judicial.peritos.exception.NotFoundException;
import mx.edu.utez.judicial.peritos.model.Expert;
import mx.edu.utez.judicial.peritos.model.ExpertForm;

public class ExpertService {

    static final String UNKNOWN_SPECIALTY = "Elija una especialidad de la lista.";
    static final String EMAIL_TAKEN = "Ya existe un perito con este correo electrónico.";
    static final String LICENSE_TAKEN = "Ya existe un perito con esta cédula profesional.";

    private final ExpertDao expertDao;
    private final SpecialtyCatalog specialties;

    public ExpertService() {
        this(PeritosDaos.experts(), SpecialtyCatalog.getInstance());
    }

    public ExpertService(ExpertDao expertDao, SpecialtyCatalog specialties) {
        this.expertDao = expertDao;
        this.specialties = specialties;
    }

    public record Saving(Expert expert, Map<String, String> errors) {

        public Saving {
            errors = errors == null ? Map.of() : Map.copyOf(errors);
        }

        static Saving saved(Expert expert) {
            return new Saving(expert, Map.of());
        }

        static Saving rejected(Map<String, String> errors) {
            return new Saving(null, errors);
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
                && others.stream().anyMatch(expert -> expert.getEmail().equalsIgnoreCase(form.getEmail()))) {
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
        try {
            return Saving.saved(expert.withId(expertDao.insert(expert)));
        } catch (DuplicateExpertException e) {
            return Saving.rejected(duplicateError(e));
        }
    }

    public Expert get(long id) {
        return expertDao.findById(id)
            .orElseThrow(() -> new NotFoundException("El perito que busca no existe."));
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

    static Map<String, String> duplicateError(DuplicateExpertException e) {
        return e.getField() == DuplicateExpertException.Field.EMAIL
            ? Map.of("email", EMAIL_TAKEN)
            : Map.of("professionalLicense", LICENSE_TAKEN);
    }
}
