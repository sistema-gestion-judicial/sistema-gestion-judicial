package mx.edu.utez.judicial.audiencias.model;

/**
 * An admitted case file as Oficialía publishes it in GET /api/v1/case-files. The desk is the name
 * Oficialía assigned, or null while it is still pending; a party is null when it was not identified.
 */
public record OficialiaCaseFile(
    String caseFileNumber,
    String courtCode,
    String courtName,
    String subjectMatter,
    String hearingDesk, String plaintiffName,
    String defendantName) {
}
