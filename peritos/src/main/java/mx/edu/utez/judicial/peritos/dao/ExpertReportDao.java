package mx.edu.utez.judicial.peritos.dao;

import java.util.List;
import java.util.Optional;
import mx.edu.utez.judicial.peritos.model.ExpertReport;
import mx.edu.utez.judicial.peritos.model.ReportEvidence;

public interface ExpertReportDao {

    Optional<ExpertReport> findByRequest(long requestId);

    List<ExpertReport> findByExpert(long expertId);

    List<ExpertReport> findAll();

    ExpertReport save(ExpertReport report, List<ReportEvidence> added, boolean issue, String actorName);

    /**
     * Records that the system that asked for the report (Audiencias) has it. Empty when the request has no issued
     * report yet; confirming again keeps the first delivery.
     */
    Optional<ExpertReport> markDelivered(long requestId, String receipt, String client);
}
