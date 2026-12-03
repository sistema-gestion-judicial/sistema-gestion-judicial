package mx.edu.utez.judicial.peritos.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public record RequestSubmission(String idempotencyKey, String sourceRequestId, String caseFileNumber,
                                String subjectMatter, String specialty, String justification, String nextHearingAt,
                                List<Annex> annexes) {

    public RequestSubmission {
        annexes = annexes == null ? List.of() : List.copyOf(annexes);
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Annex(String fileName, String contentBase64) {
    }
}
