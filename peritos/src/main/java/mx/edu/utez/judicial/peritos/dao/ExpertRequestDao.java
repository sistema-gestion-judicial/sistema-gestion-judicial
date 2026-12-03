package mx.edu.utez.judicial.peritos.dao;

import java.util.List;
import java.util.Optional;
import mx.edu.utez.judicial.peritos.model.AssignmentRecord;
import mx.edu.utez.judicial.peritos.model.AuditAction;
import mx.edu.utez.judicial.peritos.model.ExpertRequest;

public interface ExpertRequestDao {

    List<ExpertRequest> findAll();

    Optional<ExpertRequest> findById(long id);

    Optional<ExpertRequest> findByFolio(String folio);

    Optional<ExpertRequest> findByIdempotencyKey(String idempotencyKey);

    ExpertRequest insert(ExpertRequest request, String actorType, String actorName);

    void markPending(long id, String actorType, String actorName);

    void assign(long id, AssignmentRecord assignment, AuditAction action, String actorType, String actorName);

    void recordNotice(long id, String actorType, String actorName);

    List<AssignmentRecord> findHistory(long requestId);

    List<AssignmentRecord> findAllHistory();
}
