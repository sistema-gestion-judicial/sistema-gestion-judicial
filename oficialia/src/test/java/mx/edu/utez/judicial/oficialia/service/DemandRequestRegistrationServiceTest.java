package mx.edu.utez.judicial.oficialia.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Stream;
import mx.edu.utez.judicial.oficialia.dao.InMemoryCatalogDao;
import mx.edu.utez.judicial.oficialia.dao.InMemoryDemandRequestDao;
import mx.edu.utez.judicial.oficialia.exception.AccessDeniedException;
import mx.edu.utez.judicial.oficialia.model.ActiveDemand;
import mx.edu.utez.judicial.oficialia.model.Annex;
import mx.edu.utez.judicial.oficialia.model.DemandRequest;
import mx.edu.utez.judicial.oficialia.model.DuplicityCheckForm;
import mx.edu.utez.judicial.oficialia.model.FilingType;
import mx.edu.utez.judicial.oficialia.model.RequestDetailsForm;
import mx.edu.utez.judicial.oficialia.model.RequestStatus;
import mx.edu.utez.judicial.oficialia.model.User;
import mx.edu.utez.judicial.oficialia.model.UserRole;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class DemandRequestRegistrationServiceTest {

    private final User clerk = new User("l@utez.edu.mx", "Laura Méndez", UserRole.CLERK, "Juzgado de Cuautla");
    private final InMemoryDemandRequestDao requests =
        new InMemoryDemandRequestDao(InMemoryDemandRequestDao.sampleRequests());
    private final DemandRequestRegistrationService service = new DemandRequestRegistrationService(requests,
        new InMemoryCatalogDao(), new DuplicityService(List.of(
            new ActiveDemand("Juzgado de Jojutla", "Familiar", "Primera instancia", "ROGA800101AB1", null))),
        () -> LocalDateTime.parse("2026-11-27T09:30"));

    private static DuplicityCheckForm parties(String plaintiffId) {
        DuplicityCheckForm form = new DuplicityCheckForm();
        form.setMatter("Familiar");
        form.setPlaintiffType("INDIVIDUAL");
        form.setPlaintiffName("Juan López");
        form.setPlaintiffId(plaintiffId);
        form.setDefendantUnknown(true);
        return form;
    }

    private static RequestDetailsForm details() {
        RequestDetailsForm details = new RequestDetailsForm();
        details.setPlaintiffAddress("Av. Reforma 10, Centro, Cuautla, 62740");
        details.setPlaintiffPhone("735 112 4598");
        details.setPlaintiffEmail("Juan@Ejemplo.mx");
        details.setFilingType("IN_PERSON");
        details.addAnnex(new RequestDetailsForm.AnnexUpload("Escrito inicial.pdf", 1_500_000, "application/pdf"));
        return details;
    }

    @Test
    void registersThePendingRequestWithTheNextFolioOfTheYear() {
        DemandRequestRegistrationService.Registration registration =
            service.register(clerk, parties("LOJU900512KL3"), details(), false);

        assertTrue(registration.isSaved());
        assertEquals("S-000128/2026", registration.folio());
        DemandRequest saved = requests.findByFolio("S-000128/2026").orElseThrow();
        assertEquals(RequestStatus.PENDING, saved.getStatus());
        assertEquals("12", saved.getCourtCode());
        assertEquals("Laura Méndez", saved.getCapturedBy());
        assertEquals("7351124598", saved.getPlaintiff().getPhone());
        assertEquals("juan@ejemplo.mx", saved.getPlaintiff().getEmail());
        assertEquals("Av. Reforma 10, Centro, Cuautla, 62740", saved.getPlaintiff().getAddress());
        assertFalse(saved.getDefendant().isIdentified());
        assertEquals(FilingType.IN_PERSON, saved.getFilingType());
        assertEquals(1465, saved.getAnnexes().get(0).getSizeKb());
        assertNull(saved.getDuplicityWarning());
    }

    @Test
    void aMatchStopsTheSaveUntilTheClerkContinuesAndThenTheWarningIsKept() {
        DemandRequestRegistrationService.Registration warned =
            service.register(clerk, parties("ROGA800101AB1"), details(), false);

        assertNotNull(warned.warning());
        assertFalse(warned.isSaved());

        String folio = service.register(clerk, parties("ROGA800101AB1"), details(), true).folio();
        assertEquals("Juzgado de Jojutla", requests.findByFolio(folio).orElseThrow().getDuplicityWarning().getCourtName());
    }

    @Test
    void refusesMissingDetailsAndRequestsWithoutAnnexes() {
        RequestDetailsForm empty = new RequestDetailsForm();

        DemandRequestRegistrationService.Registration rejected =
            service.register(clerk, parties("LOJU900512KL3"), empty, false);

        assertEquals(List.of("plaintiffAddress", "plaintiffPhone", "filingType", "annexes"),
            List.copyOf(rejected.errors().keySet()));
        assertTrue(requests.findByFolio("S-000128/2026").isEmpty());
    }

    @Test
    void acceptsOnlyPdfAnnexesOfUpToTenMegabytes() {
        RequestDetailsForm word = details();
        word.getAnnexes().clear();
        word.addAnnex(new RequestDetailsForm.AnnexUpload("demanda.docx", 1000, "application/msword"));
        RequestDetailsForm heavy = details();
        heavy.addAnnex(new RequestDetailsForm.AnnexUpload("pruebas.pdf", 11L * 1024 * 1024, "application/pdf"));

        assertTrue(service.register(clerk, parties("LOJU900512KL3"), word, false).errors().containsKey("annexes"));
        assertTrue(service.register(clerk, parties("LOJU900512KL3"), heavy, false).errors().containsKey("annexes"));
    }

    @Test
    void checksStepOneAgainBeforeSaving() {
        DuplicityCheckForm invalid = parties("NO-ES-RFC");

        assertTrue(service.register(clerk, invalid, details(), false).errors().containsKey("plaintiffId"));
    }

    @Test
    void needsTheCourtOfTheClerk() {
        User unknownCourt = new User("x@utez.edu.mx", "Rosa Vega", UserRole.CLERK, "Juzgado que no existe");

        assertThrows(AccessDeniedException.class,
            () -> service.register(unknownCourt, parties("LOJU900512KL3"), details(), false));
    }

    private DemandRequestRegistrationService keepingFilesIn(InMemoryDemandRequestDao dao, Path folder) {
        return new DemandRequestRegistrationService(dao, new InMemoryCatalogDao(), new DuplicityService(List.of()),
            () -> LocalDateTime.parse("2026-11-27T09:30"), new AnnexStorage(folder));
    }

    private static RequestDetailsForm detailsWithFile(String fileName, String content) {
        RequestDetailsForm details = details();
        details.getAnnexes().clear();
        byte[] bytes = content.getBytes(StandardCharsets.UTF_8);
        details.addAnnex(new RequestDetailsForm.AnnexUpload(fileName, bytes.length, "application/pdf",
            () -> new ByteArrayInputStream(bytes)));
        return details;
    }

    private static long filesIn(Path folder) throws Exception {
        try (Stream<Path> files = Files.walk(folder)) {
            return files.filter(Files::isRegularFile).count();
        }
    }

    @Test
    void keepsThePdfOfEachAnnexSoItCanBeOpened(@TempDir Path folder) throws Exception {
        DemandRequestRegistrationService keeping = keepingFilesIn(requests, folder);

        String folio = keeping.register(clerk, parties("LOJU900512KL3"),
            detailsWithFile("Escrito inicial.pdf", "%PDF-1.7 escrito"), false).folio();

        Annex annex = requests.findByFolio(folio).orElseThrow().getAnnexes().get(0);
        assertTrue(annex.isStored());
        assertEquals("%PDF-1.7 escrito", Files.readString(new AnnexStorage(folder).find(annex.getStoredPath())
            .orElseThrow()));
    }

    @Test
    void refusesAFileThatIsNotReallyAPdfAndKeepsNothing(@TempDir Path folder) throws Exception {
        DemandRequestRegistrationService keeping = keepingFilesIn(requests, folder);

        DemandRequestRegistrationService.Registration registration = keeping.register(clerk,
            parties("LOJU900512KL3"), detailsWithFile("demanda.pdf", "PK zip renombrado"), false);

        assertFalse(registration.isSaved());
        assertEquals(DemandRequestRegistrationService.NOT_A_PDF, registration.errors().get("annexes"));
        assertEquals(0, filesIn(folder));
    }

    @Test
    void removesTheKeptFilesWhenTheRequestCannotBeSaved(@TempDir Path folder) throws Exception {
        InMemoryDemandRequestDao failing = new InMemoryDemandRequestDao(List.of()) {
            @Override
            public synchronized String register(DemandRequest draft, User clerk, LocalDateTime registeredAt) {
                throw new IllegalStateException("database down");
            }
        };
        DemandRequestRegistrationService keeping = keepingFilesIn(failing, folder);

        assertThrows(IllegalStateException.class, () -> keeping.register(clerk, parties("LOJU900512KL3"),
            detailsWithFile("Escrito inicial.pdf", "%PDF-1.7 escrito"), false));
        assertEquals(0, filesIn(folder));
    }
}
