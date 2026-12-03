package mx.edu.utez.judicial.peritos.client;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record OficialiaCaseFile(String caseFileNumber, String subjectMatter, Court court, Party plaintiff,
                                Party defendant) {

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Court(String code, String name) {

        public String getName() {
            return name;
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Party(boolean identified, String name) {

        public String getText() {
            return identified && name != null ? name : "Sin identificar";
        }
    }

    public Court getCourt() {
        return court;
    }

    public String getCourtName() {
        return court == null || court.name() == null ? null : court.name();
    }

    public String getPlaintiffName() {
        return plaintiff == null ? "Sin identificar" : plaintiff.getText();
    }

    public String getDefendantName() {
        return defendant == null ? "Sin identificar" : defendant.getText();
    }

    public String getPartiesText() {
        return getPlaintiffName() + " vs. " + getDefendantName();
    }
}
