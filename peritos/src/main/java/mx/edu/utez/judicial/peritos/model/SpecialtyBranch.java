package mx.edu.utez.judicial.peritos.model;

import java.util.List;

public class SpecialtyBranch {

    private final String name;
    private final List<String> specialties;

    public SpecialtyBranch(String name, List<String> specialties) {
        this.name = name;
        this.specialties = specialties == null ? List.of() : List.copyOf(specialties);
    }

    public String getName() {
        return name;
    }

    public List<String> getSpecialties() {
        return specialties;
    }
}
