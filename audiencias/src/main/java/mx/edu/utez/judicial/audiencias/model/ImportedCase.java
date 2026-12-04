package mx.edu.utez.judicial.audiencias.model;

import java.time.LocalDate;

/** A case file as Oficialía shares it; plaintiff or defendant are null when anonymous or unknown. */
public record ImportedCase(String caseNumber, String courtCode, String matter, String plaintiff, String defendant,
                           String deskName, LocalDate receivedDate) {
}
