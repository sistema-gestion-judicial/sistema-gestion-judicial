package mx.edu.utez.judicial.peritos.dao;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.List;
import mx.edu.utez.judicial.peritos.exception.ReportLockedException;
import mx.edu.utez.judicial.peritos.model.AuditAction;
import mx.edu.utez.judicial.peritos.model.DeliveryStatus;
import mx.edu.utez.judicial.peritos.model.ExpertReport;
import mx.edu.utez.judicial.peritos.model.ExpertRequest;
import mx.edu.utez.judicial.peritos.model.ReportEvidence;
import mx.edu.utez.judicial.peritos.model.RequestStatus;
import org.junit.jupiter.api.Test;

class InMemoryExpertReportDaoTest {

    private final InMemoryExpertRequestDao requests = new InMemoryExpertRequestDao();
    private final InMemoryExpertReportDao reports = new InMemoryExpertReportDao(requests);
    private final ExpertRequest request = requests.insert(
        InMemoryExpertRequestDaoTest.request("k", LocalDateTime.of(2026, 3, 1, 9, 0)), "API_CLIENT", "audiencias");

    private static ReportEvidence file(String name) {
        return new ReportEvidence(null, null, name, ReportEvidence.PDF, 1024, "/tmp/" + name, LocalDateTime.now());
    }

    @Test
    void aDraftKeepsTheRequestInProgressAndCanChange() {
        ExpertReport draft = reports.save(ExpertReport.draft(request.getId(), 1, "Revisión", null, null),
            List.of(file("a.pdf")), false, "Ana López");
        ExpertReport edited = reports.save(draft.withContent("Revisión", "Respuestas", "Conclusión"),
            List.of(file("b.pdf")), false, "Ana López");

        assertTrue(edited.isDraft());
        assertEquals("Conclusión", edited.getConclusion());
        assertEquals(2, edited.getEvidence().size());
        assertEquals(DeliveryStatus.NOT_GENERATED, edited.getDelivery().status());
        assertEquals(RequestStatus.IN_PROGRESS, requests.findById(request.getId()).orElseThrow().getStatus());
    }

    @Test
    void anIssuedReportIsLockedAndWaitsForDelivery() {
        ExpertReport issued = reports.save(ExpertReport.draft(request.getId(), 1, null, null, "Conclusión"), List.of(),
            true, "Ana López");

        assertFalse(issued.isDraft());
        assertEquals(DeliveryStatus.PENDING_DELIVERY, issued.getDelivery().status());
        assertEquals(RequestStatus.CONCLUDED, requests.findById(request.getId()).orElseThrow().getStatus());
        assertTrue(requests.auditLog().findAll().stream()
            .anyMatch(entry -> AuditAction.REPORT_ISSUED.name().equals(entry.getAction())));
        assertThrows(ReportLockedException.class, () -> reports.save(issued.withContent("x", "y", "z"), List.of(),
            false, "Ana López"));
    }

    @Test
    void audienciasConfirmsAnIssuedReportOnceAndTheLogSaysSo() {
        reports.save(ExpertReport.draft(request.getId(), 1, null, null, "Conclusión"), List.of(), true, "Ana López");

        ExpertReport delivered = reports.markDelivered(request.getId(), "Recibido por audiencias", "audiencias")
            .orElseThrow();
        ExpertReport again = reports.markDelivered(request.getId(), "Otra vez", "audiencias").orElseThrow();

        assertEquals(DeliveryStatus.DELIVERED, delivered.getDelivery().status());
        assertEquals("Recibido por audiencias", again.getDelivery().receipt());
        assertEquals(1, requests.auditLog().findAll().stream()
            .filter(entry -> AuditAction.REPORT_DELIVERED.name().equals(entry.getAction())).count());
    }

    @Test
    void aDraftCannotBeConfirmedBecauseItNeverLeftTheExpert() {
        reports.save(ExpertReport.draft(request.getId(), 1, "Revisión", null, null), List.of(), false, "Ana López");

        assertTrue(reports.markDelivered(request.getId(), "x", "audiencias").isEmpty());
        assertTrue(reports.markDelivered(9999, "x", "audiencias").isEmpty());
    }
}
