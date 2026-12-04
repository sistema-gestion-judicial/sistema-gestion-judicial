package mx.edu.utez.judicial.audiencias.service;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.function.Supplier;
import java.util.logging.Logger;
import mx.edu.utez.judicial.audiencias.client.OficialiaClient;
import mx.edu.utez.judicial.audiencias.client.ServiceException;
import mx.edu.utez.judicial.audiencias.dao.cases.CaseDao;
import mx.edu.utez.judicial.audiencias.model.Case;

/**
 * Closing a case file with its first-instance resolution (the "Resolución" tab) and telling Oficialía (DFR 3.6).
 * The case closes here even when Oficialía does not answer; the report is retried in every synchronization round.
 */
public class CaseResolutionService {

    private static final Logger LOG = Logger.getLogger(CaseResolutionService.class.getName());

    /** What happened when closing: reported is false while Oficialía still has to be told. */
    public record Outcome(boolean found, boolean alreadyClosed, boolean reported) {
    }

    private final CaseDao cases;
    private final CaseImportService imports;
    private final OficialiaClient oficialia;
    private final Supplier<LocalDateTime> clock;

    public CaseResolutionService(CaseDao cases, CaseImportService imports, OficialiaClient oficialia,
                                 Supplier<LocalDateTime> clock) {
        this.cases = cases;
        this.imports = imports;
        this.oficialia = oficialia;
        this.clock = clock;
    }

    public Outcome close(String caseNumber) {
        if (caseNumber == null || caseNumber.isBlank()) {
            return new Outcome(false, false, false);
        }
        String number = caseNumber.trim();
        Optional<Integer> id = imports.caseId(number);
        if (id.isEmpty()) {
            return new Outcome(false, false, false);
        }
        Optional<Case> current = cases.findById(id.get());
        boolean alreadyClosed = current.isPresent() && current.get().getClosedAt() != null;
        if (!alreadyClosed) {
            cases.close(id.get(), clock.get().withNano(0));
        }
        return new Outcome(true, alreadyClosed, report(number));
    }

    /** Sends the resolutions Oficialía did not get; returns how many went through. */
    public int reportPending() {
        int sent = 0;
        for (String number : cases.findClosedUnreported()) {
            if (report(number)) {
                sent++;
            }
        }
        return sent;
    }

    private boolean report(String number) {
        if (oficialia == null) {
            return false;
        }
        try {
            oficialia.reportFirstInstanceResolution(number);
            cases.markResolutionReported(number, clock.get().withNano(0));
            return true;
        } catch (ServiceException e) {
            LOG.warning("Oficialía did not get the resolution of " + number + ": " + e.getMessage());
            return false;
        }
    }
}
