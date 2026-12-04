package mx.edu.utez.judicial.audiencias.client;

import mx.edu.utez.judicial.audiencias.model.OficialiaCaseFile;

import java.time.LocalDate;
import java.util.List;

/** Asks Oficialía for the case files it admitted. */
public interface CaseFileClient {
    /**
     * Case files admitted on or after the given day (the whole day, since Oficialía filters by date only).
     *
     * @throws OficialiaUnavailableException when Oficialía does not answer or answers something unusable
     */
    List<OficialiaCaseFile> fetchAdmittedSince(LocalDate since);
}
