package mx.edu.utez.judicial.peritos.dao;

public class DuplicateExpertException extends RuntimeException {

    public enum Field {
        EMAIL,
        PROFESSIONAL_LICENSE
    }

    private final Field field;

    public DuplicateExpertException(Field field, String value, Throwable cause) {
        super("Another expert already has the " + field.name().toLowerCase() + " " + value, cause);
        this.field = field;
    }

    public Field getField() {
        return field;
    }
}
