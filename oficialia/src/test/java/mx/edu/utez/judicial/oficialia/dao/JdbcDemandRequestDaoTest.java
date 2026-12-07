package mx.edu.utez.judicial.oficialia.dao;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import mx.edu.utez.judicial.common.db.Database;
import mx.edu.utez.judicial.oficialia.model.Annex;
import mx.edu.utez.judicial.oficialia.model.DemandRequest;
import mx.edu.utez.judicial.oficialia.model.DuplicityWarning;
import mx.edu.utez.judicial.oficialia.model.FilingType;
import mx.edu.utez.judicial.oficialia.model.NewUserAccount;
import mx.edu.utez.judicial.oficialia.model.Party;
import mx.edu.utez.judicial.oficialia.model.PartyRole;
import mx.edu.utez.judicial.oficialia.model.RequestStatus;
import mx.edu.utez.judicial.oficialia.model.User;
import mx.edu.utez.judicial.oficialia.model.UserRole;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Runs only against the test database described in {@link TestDatabase}.
 */
class JdbcDemandRequestDaoTest {

    private static final LocalDateTime RULED_AT = LocalDateTime.parse("2026-11-08T12:30");
    private static final String CLERK_EMAIL = "lmendez@utez.edu.mx";

    private Database database;
    private JdbcDemandRequestDao dao;
    private User clerk;

    @BeforeEach
    void freshSchema() throws Exception {
        database = TestDatabase.migrated();
        dao = new JdbcDemandRequestDao(database);
        InMemoryDemandRequestDao.sampleRequests().forEach(dao::insert);
        JdbcUserDao users = new JdbcUserDao(database);
        users.insert(new NewUserAccount("Laura", "Méndez", CLERK_EMAIL, UserRole.CLERK, "12",
            "600000:c2FsdA==:aGFzaA==", false, true));
        clerk = users.findByEmail(CLERK_EMAIL).orElseThrow().user();
    }

    @Test
    void readsBackWhatWasSavedWithPartiesAnnexesAndRuling() {
        DemandRequest penal = dao.findByFolio("OF-2026-12-00124").orElseThrow();

        assertEquals("Juzgado de Cuautla", penal.getCourtName());
        assertEquals("Juan Ruiz Hernández", penal.getPlaintiff().getName());
        assertFalse(penal.getDefendant().isIdentified());
        assertEquals(RequestStatus.ADMISSIBLE, penal.getStatus());
        assertEquals("DE-2026-12-00431", penal.getCaseFileNumber());
        assertEquals(1, penal.getAnnexes().size());
        assertEquals("Juzgado de Cuernavaca",
            dao.findByFolio("OF-2026-12-00125").orElseThrow().getDuplicityWarning().getCourtName());
        assertEquals(9, dao.findByCourt("Juzgado de Cuautla").size());
        assertEquals(10, dao.count());
    }

    @Test
    void keepsTheCaseFilesTheWarningDecisionsAndTheStatusLogOfTheSavedRequests() throws Exception {
        List<DemandRequest> samples = InMemoryDemandRequestDao.sampleRequests();
        long caseFiles = samples.stream().filter(request -> request.getCaseFileNumber() != null).count();
        long ruled = samples.stream().filter(request -> request.getStatus() != RequestStatus.PENDING).count();

        assertEquals(caseFiles, count("SELECT COUNT(*) FROM case_files"));
        assertEquals(samples.stream().filter(request -> request.getDuplicityWarning() != null).count(),
            count("SELECT COUNT(*) FROM duplicity_warning_decisions WHERE decision = 'CONTINUE'"));
        assertEquals(samples.size() + ruled, count("SELECT COUNT(*) FROM request_status_history"));
        // The sample numbers moved the sequence of their court past them
        assertEquals(431, count("SELECT last_sequence FROM case_file_sequences WHERE court_code = '12' AND year = 2026"));
    }

    @Test
    void admitsWithTheNextNumberOfTheCourtAndLogsTheRuling() throws Exception {
        String number = dao.admit(pending("OF-2026-12-00127"), clerk, RULED_AT);

        assertEquals("DE-2026-12-00432", number);
        DemandRequest saved = dao.findByFolio("OF-2026-12-00127").orElseThrow();
        assertEquals(RequestStatus.ADMISSIBLE, saved.getStatus());
        assertEquals(number, saved.getCaseFileNumber());
        assertTrue(saved.isDeskPending());
        assertEquals("Laura Méndez", saved.getRuledBy());
        assertEquals(1, count("SELECT COUNT(*) FROM case_files WHERE number = 'DE-2026-12-00432' "
            + "AND year = 2026 AND sequence = 432 AND desk_name IS NULL AND folio = 'OF-2026-12-00127'"));
        assertEquals(1, count("SELECT COUNT(*) FROM request_status_history WHERE folio = 'OF-2026-12-00127' "
            + "AND from_status = 'PENDING' AND to_status = 'ADMISSIBLE' AND changed_by = 'Laura Méndez'"));
        assertEquals(List.of("USER|" + CLERK_EMAIL + "|REQUEST_ADMITTED|OF-2026-12-00127"), auditEntries());
    }

    @Test
    void startsTheNumbersAgainEveryYear() {
        assertEquals("DE-2027-12-00001",
            dao.admit(pending("OF-2026-12-00127"), clerk, LocalDateTime.parse("2027-01-04T09:00")));
    }

    @Test
    void assignsTheDeskLaterAsTheSystemAndOnlyOnce() throws Exception {
        String number = dao.admit(pending("OF-2026-12-00127"), clerk, RULED_AT);

        dao.assignHearingDesk(number, "Mesa 1", RULED_AT.plusMinutes(1));
        dao.assignHearingDesk(number, "Mesa 3", RULED_AT.plusMinutes(2));

        DemandRequest saved = dao.findByFolio("OF-2026-12-00127").orElseThrow();
        assertEquals("Mesa 1", saved.getDeskName());
        assertFalse(saved.isDeskPending());
        assertEquals(1, count("SELECT COUNT(*) FROM case_files WHERE number = '" + number + "' AND desk_name = 'Mesa 1'"));
        assertEquals(List.of("USER|" + CLERK_EMAIL + "|REQUEST_ADMITTED|OF-2026-12-00127",
            "SYSTEM|null|HEARING_DESK_ASSIGNED|" + number), auditEntries());
    }

    @Test
    void keepsTheObservationsOfTheRulingInTheAuditLog() throws Exception {
        dao.admit(pending("OF-2026-12-00127"), clerk, RULED_AT, "Se recibió el original en ventanilla");
        dao.reject(pending("OF-2026-12-00126"), "Falta la firma del promovente.", clerk, RULED_AT, "Se avisó al abogado");

        assertEquals(1, count("SELECT COUNT(*) FROM audit_log WHERE action = 'REQUEST_ADMITTED' "
            + "AND entity_id = 'OF-2026-12-00127' AND details LIKE '%Se recibió el original en ventanilla%'"));
        assertEquals(1, count("SELECT COUNT(*) FROM audit_log WHERE action = 'REQUEST_REJECTED' "
            + "AND entity_id = 'OF-2026-12-00126' AND details LIKE '%Se avisó al abogado%'"));
    }

    @Test
    void rejectsWithTheReasonAndOpensNoCaseFile() throws Exception {
        long caseFiles = count("SELECT COUNT(*) FROM case_files");

        dao.reject(pending("OF-2026-12-00126"), "Falta la firma del promovente.", clerk, RULED_AT);

        DemandRequest saved = dao.findByFolio("OF-2026-12-00126").orElseThrow();
        assertEquals(RequestStatus.INADMISSIBLE, saved.getStatus());
        assertEquals("Falta la firma del promovente.", saved.getRejectionReason());
        assertNull(saved.getCaseFileNumber());
        assertEquals(caseFiles, count("SELECT COUNT(*) FROM case_files"));
        assertEquals(1, count("SELECT COUNT(*) FROM request_status_history WHERE folio = 'OF-2026-12-00126' "
            + "AND to_status = 'INADMISSIBLE' AND reason = 'Falta la firma del promovente.'"));
        assertEquals(List.of("USER|" + CLERK_EMAIL + "|REQUEST_REJECTED|OF-2026-12-00126"), auditEntries());
    }

    @Test
    void neverRulesTheSameRequestTwiceAndLeavesNothingHalfSaved() throws Exception {
        DemandRequest request = pending("OF-2026-12-00127");
        dao.admit(request, clerk, RULED_AT);

        assertThrows(IllegalStateException.class, () -> dao.admit(request, clerk, RULED_AT));
        assertThrows(IllegalStateException.class, () -> dao.reject(request, "Otro motivo", clerk, RULED_AT));

        assertEquals("DE-2026-12-00432", dao.findByFolio("OF-2026-12-00127").orElseThrow().getCaseFileNumber());
        assertEquals(1, auditEntries().size());
        // The failed attempts rolled back, so the next number is not skipped
        assertEquals("DE-2026-12-00433", dao.admit(pending("OF-2026-12-00126"), clerk, RULED_AT));
    }

    @Test
    void aRulingBySomeoneWithoutAnAccountIsRolledBack() throws Exception {
        User stranger = new User("nadie@utez.edu.mx", "Sin Cuenta", UserRole.CLERK, "Juzgado de Cuautla");

        assertThrows(DataAccessException.class, () -> dao.admit(pending("OF-2026-12-00127"), stranger, RULED_AT));

        assertTrue(dao.findByFolio("OF-2026-12-00127").orElseThrow().isPending());
        assertEquals(0, count("SELECT COUNT(*) FROM case_files WHERE folio = 'OF-2026-12-00127'"));
        assertEquals(431, count("SELECT last_sequence FROM case_file_sequences WHERE court_code = '12' AND year = 2026"));
    }

    @Test
    void givesDifferentNumbersToTwoClerksRulingAtTheSameTime() throws Exception {
        CountDownLatch start = new CountDownLatch(1);
        ExecutorService pool = Executors.newFixedThreadPool(2);
        try {
            Future<String> first = pool.submit(() -> {
                start.await();
                return dao.admit(pending("OF-2026-12-00127"), clerk, RULED_AT);
            });
            Future<String> second = pool.submit(() -> {
                start.await();
                return dao.admit(pending("OF-2026-12-00126"), clerk, RULED_AT);
            });
            start.countDown();

            assertEquals(Set.of("DE-2026-12-00432", "DE-2026-12-00433"), Set.of(first.get(), second.get()));
        } finally {
            pool.shutdownNow();
        }
    }

    private DemandRequest pending(String folio) {
        DemandRequest request = dao.findByFolio(folio).orElseThrow();
        assertTrue(request.isPending(), folio + " must be pending in the sample data");
        return request;
    }

    /** actor_type|author e-mail|action|entity_id of every audit entry, oldest first. */
    private List<String> auditEntries() throws Exception {
        try (Connection connection = database.getConnection(); Statement statement = connection.createStatement();
             ResultSet rows = statement.executeQuery("SELECT a.actor_type, u.email, a.action, a.entity_id "
                 + "FROM audit_log a LEFT JOIN users u ON u.id = a.actor_user_id ORDER BY a.id")) {
            List<String> entries = new ArrayList<>();
            while (rows.next()) {
                entries.add(rows.getString(1) + "|" + rows.getString(2) + "|" + rows.getString(3) + "|"
                    + rows.getString(4));
            }
            return entries;
        }
    }

    private int count(String sql) throws Exception {
        try (Connection connection = database.getConnection(); Statement statement = connection.createStatement();
             ResultSet rows = statement.executeQuery(sql)) {
            rows.next();
            return rows.getInt(1);
        }
    }

    @Test
    void registersWithFolioDetailsAndAuditAndNeverRepeatsTheFolio() throws Exception {
        DemandRequest draft = new DemandRequest("", LocalDate.parse("2026-11-27"), "Juzgado de Cuautla", "12",
            "Civil", new Party(PartyRole.PLAINTIFF, "Juan López", "Persona física", "LOJU900512KL3", "7351124598",
                null, "Av. Reforma 10, Cuautla"), Party.unidentified(PartyRole.DEFENDANT), null, "Laura Méndez",
            List.of(new Annex("Escrito inicial.pdf", 1465)), null);
        draft.setFilingType(FilingType.MAIL);

        String first = dao.register(draft, clerk, LocalDateTime.parse("2026-11-27T09:30"));
        String second = dao.register(draft, clerk, LocalDateTime.parse("2026-11-27T09:31"));

        assertEquals("OF-2026-12-00128", first);
        assertEquals("OF-2026-12-00129", second);
        DemandRequest saved = dao.findByFolio(first).orElseThrow();
        assertTrue(saved.isPending());
        assertEquals(FilingType.MAIL, saved.getFilingType());
        assertEquals("Av. Reforma 10, Cuautla", saved.getPlaintiff().getAddress());
        assertEquals(1, saved.getAnnexes().size());
        assertTrue(auditEntries().contains("USER|lmendez@utez.edu.mx|REQUEST_REGISTERED|OF-2026-12-00128"));
        assertEquals("OF-2027-12-00001", dao.register(draft, clerk, LocalDateTime.parse("2027-01-02T09:00")));
    }

    @Test
    void keepsACancelledAttemptWithoutARequest() throws Exception {
        dao.recordCancelledAttempt("12", "Juzgado de Jojutla", "Familiar", clerk, RULED_AT);

        assertEquals(1, count("SELECT COUNT(*) FROM duplicity_warning_decisions "
            + "WHERE decision = 'CANCEL' AND folio IS NULL AND decided_by = 'Laura Méndez'"));
    }

    void correctsAPendingRequestAndWritesTheAuditLog() throws Exception {
        DemandRequest current = dao.findByFolio("OF-2026-12-00127").orElseThrow();
        DemandRequest corrected = new DemandRequest(current.getFolio(), current.getReceivedDate(),
            current.getCourtName(), current.getCourtCode(), "Civil", current.getPlaintiff(),
            Party.unidentified(PartyRole.DEFENDANT), "Lic. Rosa Campos", current.getCapturedBy(),
            current.getAnnexes(), null);

        dao.correct(corrected, new DuplicityWarning("Juzgado de Jojutla", "Civil", "Continuó con la corrección"),
            clerk, RULED_AT);

        DemandRequest saved = dao.findByFolio("OF-2026-12-00127").orElseThrow();
        assertEquals("Civil", saved.getMatter());
        assertEquals("Lic. Rosa Campos", saved.getLegalRepresentative());
        assertFalse(saved.getDefendant().isIdentified());
        assertEquals("Juzgado de Jojutla", saved.getDuplicityWarning().getCourtName());
        assertEquals(current.getAnnexes().size(), saved.getAnnexes().size());
        assertTrue(auditEntries().contains("USER|lmendez@utez.edu.mx|REQUEST_CORRECTED|OF-2026-12-00127"));
    }

    @Test
    void refusesToCorrectARuledRequest() {
        DemandRequest request = pending("OF-2026-12-00127");
        dao.admit(request, clerk, RULED_AT);

        assertThrows(IllegalStateException.class, () -> dao.correct(request, null, clerk, RULED_AT));
    }
}
