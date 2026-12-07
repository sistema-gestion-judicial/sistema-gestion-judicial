package mx.edu.utez.judicial.audiencias.service;

import java.util.List;
import java.util.Optional;
import java.util.logging.Logger;
import mx.edu.utez.judicial.audiencias.client.OficialiaClient;
import mx.edu.utez.judicial.audiencias.dao.cases.CaseDao;
import mx.edu.utez.judicial.audiencias.model.ImportedCase;

/**
 * Brings the case files Oficialía declared admissible into Audiencias (#65), so hearings and expert requests
 * hang from a real case file. Runs every few minutes ({@code IntegrationListener}) and on demand when a lawyer
 * opens a case file that has not arrived yet.
 */
public class CaseImportService {

    private static final Logger LOG = Logger.getLogger(CaseImportService.class.getName());

    private final CaseDao cases;
    private final OficialiaClient oficialia;

    /** Without a client (no OFICIALIA_API_URL) nothing is imported. */
    public CaseImportService(CaseDao cases, OficialiaClient oficialia) {
        this.cases = cases;
        this.oficialia = oficialia;
    }

    /** Imports every case file; returns how many. Throws ServiceException when Oficialía does not answer. */
    public int importAll() {
        if (oficialia == null) {
            return 0;
        }
        List<ImportedCase> found = oficialia.caseFiles();
        found.forEach(cases::saveImported);
        LOG.info(() -> "Imported " + found.size() + " case files from Oficialía");
        return found.size();
    }

    /** The id of the case, importing it from Oficialía when it is not here yet; empty when nobody has it. */
    public Optional<Integer> caseId(String caseNumber) {
        Optional<Integer> local = cases.findByCaseNumber(caseNumber).map(found -> found.getId());
        if (local.isPresent() || oficialia == null) {
            return local;
        }
        return oficialia.caseFile(caseNumber).map(cases::saveImported);
    }

    public List<ImportedCase> imported() {
        return cases.findImported();
    }
}
