package mx.edu.utez.judicial.peritos.model;

public enum PhoneCountry {
    MX("+52", "México"),
    US("+1", "Estados Unidos y Canadá"),
    GT("+502", "Guatemala"),
    SV("+503", "El Salvador"),
    HN("+504", "Honduras"),
    CR("+506", "Costa Rica"),
    CO("+57", "Colombia"),
    VE("+58", "Venezuela"),
    PE("+51", "Perú"),
    AR("+54", "Argentina"),
    CL("+56", "Chile"),
    BR("+55", "Brasil"),
    ES("+34", "España");

    private final String dialCode;
    private final String label;

    PhoneCountry(String dialCode, String label) {
        this.dialCode = dialCode;
        this.label = label;
    }

    public String getDialCode() {
        return dialCode;
    }

    public String getLabel() {
        return label;
    }

    public static boolean isKnown(String dialCode) {
        for (PhoneCountry country : values()) {
            if (country.dialCode.equals(dialCode)) {
                return true;
            }
        }
        return false;
    }
}
