package mx.edu.utez.judicial.audiencias.service;

import java.util.Optional;
import mx.edu.utez.judicial.audiencias.client.OficialiaClient;
import mx.edu.utez.judicial.audiencias.client.PeritosClient;
import mx.edu.utez.judicial.audiencias.dao.HearingsDaos;
import mx.edu.utez.judicial.audiencias.dao.cases.JdbcCaseDao;
import mx.edu.utez.judicial.audiencias.dao.expert.JdbcExpertRequestDao;

/**
 * The services that talk to the other systems, built once from the environment: AUDIENCIAS_DB_URL for the
 * database, OFICIALIA_API_URL/OFICIALIA_API_KEY and PERITOS_API_URL/PERITOS_API_KEY for the other systems.
 * Empty when there is no database.
 */
public final class Integrations {

    private static final Optional<CaseImportService> CASES = HearingsDaos.database()
        .map(database -> new CaseImportService(new JdbcCaseDao(database), OficialiaClient.fromEnvironment().orElse(null)));

    private static final Optional<ExpertRequestService> EXPERT_REQUESTS = HearingsDaos.database()
        .flatMap(database -> CASES.map(cases -> {
            ExpertReportStorageService storage = new ExpertReportStorageService(
                new mx.edu.utez.judicial.audiencias.dao.workspace.JdbcWorkspaceDao(database),
                new CaseDocumentService());
            return new ExpertRequestService(new JdbcExpertRequestDao(database), cases,
                PeritosClient.fromEnvironment().orElse(null),
                new mx.edu.utez.judicial.audiencias.dao.board.CaseBoardDao(database)::nextHearing,
                (req, report) -> {
                    try {
                        storage.attachToCaseFile(req, report, java.util.List.of(), "Peritos");
                    } catch (java.io.IOException e) {
                        java.util.logging.Logger.getLogger(Integrations.class.getName())
                            .log(java.util.logging.Level.WARNING,
                                "Could not store PDF for expert report " + req.folio(), e);
                    }
                });
        }));

    private static final Optional<CaseResolutionService> RESOLUTIONS = HearingsDaos.database()
        .flatMap(database -> CASES.map(cases -> new CaseResolutionService(new JdbcCaseDao(database), cases,
            OficialiaClient.fromEnvironment().orElse(null), java.time.LocalDateTime::now)));

    private Integrations() {
    }

    public static Optional<CaseImportService> cases() {
        return CASES;
    }

    public static Optional<CaseResolutionService> resolutions() {
        return RESOLUTIONS;
    }

    public static Optional<ExpertRequestService> expertRequests() {
        return EXPERT_REQUESTS;
    }
}
