package mx.edu.utez.judicial.audiencias.dao.cases;

import mx.edu.utez.judicial.audiencias.model.Case;
import mx.edu.utez.judicial.audiencias.model.ImportedCase;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface CaseDao {
    Optional<Case> findById(int id);
    Optional<Case> findByCaseNumber(String caseNumber);
    List<Case> findAll();
    List<Case> findActive();
    List<Case> findByCourtAndMatter(String courtId, String matter);
    int insert(Case caseEntity);

    /**
     * Saves a case file shared by Oficialía: creates it the first time and afterwards refreshes its parties and
     * desk, because Oficialía may assign the desk later. Returns the id of the case.
     */
    int saveImported(ImportedCase imported);

    /** The cases that came from Oficialía, newest first. */
    List<ImportedCase> findImported();
    void close(int id, LocalDateTime closedAt);
    /** Numbers of the closed cases whose resolution Oficialía has not been told about yet. */
    List<String> findClosedUnreported();
    void markResolutionReported(String caseNumber, LocalDateTime reportedAt);
    /** Records where the single merged PDF of the case's documents was saved, and when. */
    void saveCompiledDocument(int id, String compiledUrl, LocalDateTime compiledAt);

    /** Clears the compiled PDF reference; call this whenever the case's documents change. */
    void invalidateCompiledDocument(int id);
}
