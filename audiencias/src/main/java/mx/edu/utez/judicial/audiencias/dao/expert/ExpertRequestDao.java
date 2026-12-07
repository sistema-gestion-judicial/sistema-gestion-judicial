package mx.edu.utez.judicial.audiencias.dao.expert;

import java.util.List;
import java.util.Optional;
import mx.edu.utez.judicial.audiencias.client.PeritosClient;
import mx.edu.utez.judicial.audiencias.model.expert.ExpertRequest;

/** The expert requests Audiencias sends to Peritos. */
public interface ExpertRequestDao {

    /** Saves a new request (still not sent) and returns it with its id. */
    ExpertRequest insert(ExpertRequest request);

    List<ExpertRequest> findByCaseNumber(String caseNumber);

    Optional<ExpertRequest> findByFolio(String folio);

    /** Not sent yet, or the last try failed. */
    List<ExpertRequest> findUnsent();

    /** Sent, and their report is not stored and confirmed yet. */
    List<ExpertRequest> findOpen();

    /** Keeps what Peritos answered: folio, status and, when issued, the report. */
    void saveStatus(int id, PeritosClient.Status status);

    void saveSendError(int id, String error);

    void markReportConfirmed(int id);
}
