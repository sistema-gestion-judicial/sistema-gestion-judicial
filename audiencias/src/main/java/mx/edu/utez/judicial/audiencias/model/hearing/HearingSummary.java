package mx.edu.utez.judicial.audiencias.model.hearing;

import java.time.LocalDateTime;

/** A hearing as the other systems see it: when, where and in what state; the date is null until scheduled. */
public record HearingSummary(int id, String caseNumber, LocalDateTime scheduledAt, HearingStatus status,
                             String courtroom, String deskName) {
}
