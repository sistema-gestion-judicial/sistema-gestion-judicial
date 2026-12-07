package mx.edu.utez.judicial.peritos.model;

/** The PDF files every expert must have on record. */
public enum DocumentKind {
    LICENSE("Cédula profesional", "license"),
    CERTIFICATION("Certificación", "certification");

    private final String label;
    private final String field;

    DocumentKind(String label, String field) {
        this.label = label;
        this.field = field;
    }

    public String getLabel() {
        return label;
    }

    /** Name of the form field that carries the file. */
    public String getField() {
        return field;
    }

    public String getName() {
        return name();
    }

    public static DocumentKind fromCode(String code) {
        if (code == null) {
            return null;
        }
        for (DocumentKind kind : values()) {
            if (kind.name().equals(code)) {
                return kind;
            }
        }
        return null;
    }
}
