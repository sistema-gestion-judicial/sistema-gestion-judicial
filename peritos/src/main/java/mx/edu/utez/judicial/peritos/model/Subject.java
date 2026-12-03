package mx.edu.utez.judicial.peritos.model;

public enum Subject {
    CIV("Civil"),
    FAM("Familiar"),
    MER("Mercantil"),
    PEN("Penal");

    private final String label;

    Subject(String label) {
        this.label = label;
    }

    public String getCode() {
        return name();
    }

    public String getLabel() {
        return label;
    }
}
