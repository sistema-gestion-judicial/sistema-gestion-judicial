package mx.edu.utez.judicial.peritos.service;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.LocalDate;
import java.util.List;
import mx.edu.utez.judicial.peritos.dao.InMemoryExpertDao;
import mx.edu.utez.judicial.peritos.dao.InMemoryExpertRequestDao;
import mx.edu.utez.judicial.peritos.model.CertificationStatus;
import mx.edu.utez.judicial.peritos.model.Expert;
import mx.edu.utez.judicial.peritos.model.ExpertRequest;
import mx.edu.utez.judicial.peritos.model.Notice;
import mx.edu.utez.judicial.peritos.model.RequestStatus;
import mx.edu.utez.judicial.peritos.model.Subject;
import org.junit.jupiter.api.Test;

class NoticeServiceTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 12, 2);

    private final InMemoryExpertDao dao = new InMemoryExpertDao();
    private final NoticeService service = new NoticeService(dao, () -> TODAY);

    @Test
    void warnsAboutCertificationsThatExpireWithinThirtyDays() {
        add("Raul", "Ibarra", TODAY.plusDays(28), true);
        add("Ana", "Lopez", TODAY.plusDays(30), true);
        add("Luis", "Perez", TODAY.plusDays(31), true);
        add("Maria", "Soto", TODAY.minusDays(1), true);
        add("Sofia", "Nava", TODAY.plusDays(5), false);
        add("Jorge", "Ramirez", null, true);

        List<Notice> notices = service.adminNotices();

        assertEquals(List.of("Ana Lopez", "Raul Ibarra"),
            notices.stream().map(notice -> notice.getDetail().substring(0, notice.getDetail().indexOf(" \u00b7"))).toList());
        assertEquals(NoticeService.EXPIRY_TITLE, notices.get(0).getTitle());
        assertEquals(TODAY, notices.get(0).getDate());
        assertEquals("Ana Lopez \u00b7 su certificaci\u00f3n vence el 01/01/2027", notices.get(0).getDetail());
    }

    private void add(String firstName, String lastName, LocalDate expiry, boolean active) {
        dao.insert(new Expert(null, firstName, lastName, firstName.toLowerCase() + "@peritos.mx", null,
            firstName, "Arquitectura", List.of(Subject.CIV), CertificationStatus.VALID, expiry, active));
    }

    @Test
    void warnsAboutRequestsWithoutAnExpert() {
        InMemoryExpertRequestDao requests = new InMemoryExpertRequestDao();
        long id = requests.insert(new ExpertRequest(null, null, null, "k",
            "DE-2026-12-00431", Subject.PEN, "Criminalística", "Motivo",
            RequestStatus.RECEIVED, null, null, null,
            TODAY.atTime(9, 0), List.of()), "API_CLIENT", "audiencias").getId();
        requests.markPending(id, "SYSTEM", null);

        List<Notice> notices = new NoticeService(dao, requests, () -> TODAY).adminNotices();

        assertEquals(1, notices.size());
        assertEquals(NoticeService.UNASSIGNED_TITLE, notices.get(0).getTitle());
        assertEquals("/requests/detail?folio=PER-2026-0001", notices.get(0).getLink());
    }
}
