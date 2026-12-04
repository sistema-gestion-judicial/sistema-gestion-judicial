package mx.edu.utez.judicial.audiencias.model;

import java.time.LocalDate;

/**
 * A case file as Oficialía shares it; plaintiff or defendant are null when anonymous or unknown. An anonymous
 * plaintiff comes with the phone they left so the court can summon them (plaintiffContactPhone); Audiencias
 * registers their name later.
 */
public record ImportedCase(String caseNumber, String courtCode, String matter, String plaintiff, String defendant,
                           String deskName, LocalDate receivedDate, String plaintiffContactPhone) {
}
