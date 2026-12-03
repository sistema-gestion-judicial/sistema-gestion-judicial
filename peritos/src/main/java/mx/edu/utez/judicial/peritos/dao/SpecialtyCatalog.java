package mx.edu.utez.judicial.peritos.dao;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import mx.edu.utez.judicial.common.api.ApiJson;
import mx.edu.utez.judicial.peritos.model.SpecialtyBranch;
import tools.jackson.core.type.TypeReference;

public class SpecialtyCatalog {

    private static final String RESOURCE = "/catalog/specialties.json";

    private static final SpecialtyCatalog INSTANCE = new SpecialtyCatalog();

    private final List<SpecialtyBranch> branches;
    private final Set<String> names;

    private record Entry(String branch, List<String> specialties) {
    }

    SpecialtyCatalog() {
        try (InputStream input = SpecialtyCatalog.class.getResourceAsStream(RESOURCE)) {
            if (input == null) {
                throw new IllegalStateException("The specialty catalog " + RESOURCE + " is missing");
            }
            List<Entry> entries = ApiJson.MAPPER.readValue(input, new TypeReference<List<Entry>>() { });
            branches = entries.stream().map(entry -> new SpecialtyBranch(entry.branch(), entry.specialties())).toList();
        } catch (IOException e) {
            throw new UncheckedIOException("The specialty catalog could not be read", e);
        }
        names = branches.stream()
            .flatMap(branch -> branch.getSpecialties().stream())
            .collect(Collectors.toUnmodifiableSet());
    }

    public static SpecialtyCatalog getInstance() {
        return INSTANCE;
    }

    public List<SpecialtyBranch> findAll() {
        return branches;
    }

    public boolean exists(String specialty) {
        return specialty != null && names.contains(specialty);
    }
}
