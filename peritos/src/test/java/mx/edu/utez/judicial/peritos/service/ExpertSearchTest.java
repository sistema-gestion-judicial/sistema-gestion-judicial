package mx.edu.utez.judicial.peritos.service;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import mx.edu.utez.judicial.peritos.dao.InMemoryExpertDao;
import mx.edu.utez.judicial.peritos.dao.SpecialtyCatalog;
import mx.edu.utez.judicial.peritos.model.CertificationStatus;
import mx.edu.utez.judicial.peritos.model.Expert;
import mx.edu.utez.judicial.peritos.model.ExpertSummary;
import mx.edu.utez.judicial.peritos.model.ResultPage;
import mx.edu.utez.judicial.peritos.model.Subject;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ExpertSearchTest {

    private final InMemoryExpertDao dao = new InMemoryExpertDao();
    private final ExpertService service = new ExpertService(dao, SpecialtyCatalog.getInstance());

    @BeforeEach
    void setUp() {
        add("Ana", "L\u00f3pez Ruiz", List.of(Subject.CIV, Subject.FAM), CertificationStatus.VALID, true);
        add("Luis", "P\u00e9rez Ortiz", List.of(Subject.PEN), CertificationStatus.VALID, true);
        add("Mar\u00eda", "Soto Vega", List.of(Subject.MER), CertificationStatus.VALID, false);
        add("Jorge", "Ram\u00edrez D\u00edaz", List.of(Subject.CIV), CertificationStatus.IN_REVIEW, true);
        add("Sof\u00eda", "Nava Arce", List.of(Subject.FAM), CertificationStatus.VALID, true);
        add("Ra\u00fal", "Ibarra Le\u00f3n", List.of(Subject.PEN, Subject.CIV), CertificationStatus.EXPIRED, false);
    }

    @Test
    void pagesFiveExpertsAtATime() {
        ResultPage<Expert> first = service.search("", "", null, 1);
        ResultPage<Expert> second = service.search("", "", null, 2);

        assertEquals(5, first.getItems().size());
        assertEquals(2, first.getTotalPages());
        assertEquals(6, second.getFirstItem());
        assertEquals(1, second.getItems().size());
    }

    @Test
    void searchesByNameOrSubjectIgnoringAccentsAndCase() {
        assertEquals(List.of("Jorge Ram\u00edrez D\u00edaz"), names(service.search("ramirez", "", null, 1)));
        assertEquals(List.of("Luis P\u00e9rez Ortiz", "Ra\u00fal Ibarra Le\u00f3n"),
            names(service.search("PENAL", "", null, 1)).stream().sorted().toList());
    }

    @Test
    void filtersBySubjectAndStatus() {
        assertEquals(List.of("Ana L\u00f3pez Ruiz", "Jorge Ram\u00edrez D\u00edaz"),
            names(service.search("", "CIV", true, 1)).stream().sorted().toList());
        assertEquals(2, service.search("", "", false, 1).getTotalItems());
    }

    @Test
    void anUnknownPageShowsTheClosestOne() {
        assertEquals(2, service.search("", "", null, 9).getNumber());
        assertEquals(1, service.search("", "", null, -3).getNumber());
    }

    @Test
    void countsTheSummary() {
        ExpertSummary summary = service.summary();

        assertEquals(6, summary.getTotal());
        assertEquals(4, summary.getActive());
        assertEquals(2, summary.getInactive());
    }

    private void add(String firstName, String lastName, List<Subject> subjects, CertificationStatus status,
                     boolean active) {
        dao.insert(new Expert(null, firstName, lastName, firstName.toLowerCase() + "@peritos.mx", null,
            String.valueOf(dao.findAll().size() + 1), "Arquitectura", subjects, status, null, active));
    }

    private static List<String> names(ResultPage<Expert> page) {
        return page.getItems().stream().map(Expert::getFullName).toList();
    }
}
