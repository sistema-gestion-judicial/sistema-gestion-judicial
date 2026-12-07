package mx.edu.utez.judicial.audiencias.service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.BiConsumer;
import java.util.logging.Level;
import java.util.logging.Logger;
import mx.edu.utez.judicial.audiencias.client.PeritosClient;
import mx.edu.utez.judicial.audiencias.client.ServiceException;
import mx.edu.utez.judicial.audiencias.dao.expert.ExpertRequestDao;
import mx.edu.utez.judicial.audiencias.model.expert.ExpertRequest;

/**
 * Expert requests (#66): the lawyer asks for a peritaje of a case file, Audiencias keeps it and sends it to Peritos,
 * follows its status and stores the report when the expert issues it, then tells Peritos it arrived.
 *
 * <p>The request is saved first and sent after, with an idempotency key: if Peritos is down it stays "not sent"
 * and the next round sends it, and a retry of a request Peritos already has never creates a second one.
 */
public class ExpertRequestService {

    private static final Logger LOG = Logger.getLogger(ExpertRequestService.class.getName());
    static final int MAX_JUSTIFICATION = 2000;

    private final ExpertRequestDao requests;
    private final CaseImportService cases;
    private final PeritosClient peritos;
    private final java.util.function.Function<String, java.util.Optional<java.time.LocalDateTime>> nextHearing;
    private final BiConsumer<ExpertRequest, ExpertRequest.ExpertReport> onReportReceived;

    /** Without a client (no PERITOS_API_URL) the requests are kept and wait to be sent. */
    public ExpertRequestService(ExpertRequestDao requests, CaseImportService cases, PeritosClient peritos) {
        this(requests, cases, peritos, caseNumber -> java.util.Optional.empty(), null);
    }

    /** nextHearing gives the next pending hearing of a case file, which Peritos shows to the expert. */
    public ExpertRequestService(ExpertRequestDao requests, CaseImportService cases, PeritosClient peritos,
                                java.util.function.Function<String, java.util.Optional<java.time.LocalDateTime>> nextHearing) {
        this(requests, cases, peritos, nextHearing, null);
    }

    public ExpertRequestService(ExpertRequestDao requests, CaseImportService cases, PeritosClient peritos,
                                java.util.function.Function<String, java.util.Optional<java.time.LocalDateTime>> nextHearing,
                                BiConsumer<ExpertRequest, ExpertRequest.ExpertReport> onReportReceived) {
        this.requests = requests;
        this.cases = cases;
        this.peritos = peritos;
        this.nextHearing = nextHearing;
        this.onReportReceived = onReportReceived;
    }

    /** The result of asking: the saved request, or the reason per field why it was not accepted. */
    public record Outcome(ExpertRequest request, Map<String, String> errors) {

        public boolean isAccepted() {
            return errors.isEmpty();
        }
    }

    public Outcome request(String caseNumber, String specialty, String justification, String requestedBy) {
        Map<String, String> errors = new LinkedHashMap<>();
        String number = trim(caseNumber);
        String chosen = trim(specialty);
        String reason = trim(justification);
        if (chosen.isEmpty()) {
            errors.put("specialty", "Elige la especialidad que se necesita.");
        }
        if (reason.isEmpty()) {
            errors.put("justification", "Escribe la razón o justificación del peritaje.");
        } else if (reason.length() > MAX_JUSTIFICATION) {
            errors.put("justification", "La justificación admite hasta " + MAX_JUSTIFICATION + " caracteres.");
        }
        Optional<Integer> caseId = Optional.empty();
        if (number.isEmpty()) {
            errors.put("caseNumber", "Falta el número de expediente.");
        } else {
            try {
                caseId = cases.caseId(number);
            } catch (ServiceException e) {
                errors.put("caseNumber", "No se pudo consultar el expediente en Oficialía; intenta de nuevo.");
            }
            if (caseId.isEmpty() && !errors.containsKey("caseNumber")) {
                errors.put("caseNumber", "Oficialía no tiene un expediente " + number + ".");
            }
        }
        if (!errors.isEmpty()) {
            return new Outcome(null, errors);
        }
        ExpertRequest saved = requests.insert(new ExpertRequest(null, caseId.get(), number, null,
            UUID.randomUUID().toString(), chosen, reason, requestedBy, null, null, ExpertRequest.NOT_SENT, null,
            null, null, false));
        send(saved);
        return new Outcome(requests.findByCaseNumber(number).stream()
            .filter(found -> found.id().equals(saved.id())).findFirst().orElse(saved), Map.of());
    }

    /** The requests of a case file, newest first, after asking Peritos for news of the open ones. */
    public List<ExpertRequest> forCase(String caseNumber) {
        requests.findByCaseNumber(trim(caseNumber)).stream()
            .filter(found -> !found.isSent() || !found.reportConfirmed())
            .forEach(found -> {
                if (found.isSent()) {
                    refresh(found);
                } else {
                    send(found);
                }
            });
        return requests.findByCaseNumber(trim(caseNumber));
    }

    /** One round of the background job: sends what is pending and follows what is open. */
    public void synchronize() {
        requests.findUnsent().forEach(this::send);
        requests.findOpen().forEach(this::refresh);
    }

    /** The specialty catalog of Peritos; empty when Peritos is not configured or does not answer. */
    public List<PeritosClient.Branch> specialties() {
        if (peritos == null) {
            return List.of();
        }
        try {
            return peritos.specialties();
        } catch (ServiceException e) {
            LOG.warning("Could not read the specialties of Peritos: " + e.getMessage());
            return new ArrayList<>();
        }
    }

    private void send(ExpertRequest request) {
        if (peritos == null) {
            requests.saveSendError(request.id(), "Peritos no está configurado (PERITOS_API_URL)");
            return;
        }
        try {
            requests.saveStatus(request.id(), peritos.send(request, nextHearing.apply(request.caseNumber()).orElse(null)));
        } catch (ServiceException e) {
            LOG.log(Level.WARNING, "Expert request " + request.id() + " not sent: " + e.getMessage());
            requests.saveSendError(request.id(), e.getMessage());
        }
    }

    private void refresh(ExpertRequest request) {
        if (peritos == null) {
            return;
        }
        try {
            PeritosClient.Status status = peritos.status(request.folio());
            requests.saveStatus(request.id(), status);
            if (status.report() != null) {
                if (onReportReceived != null) {
                    onReportReceived.accept(request, status.report());
                }
                peritos.confirmReport(request.folio());
                requests.markReportConfirmed(request.id());
            }
        } catch (ServiceException e) {
            LOG.warning("Could not follow expert request " + request.folio() + ": " + e.getMessage());
        }
    }

    private static String trim(String value) {
        return value == null ? "" : value.trim();
    }
}
