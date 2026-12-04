package mx.edu.utez.judicial.peritos.service;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;
import java.util.regex.Pattern;
import mx.edu.utez.judicial.peritos.dao.ExpertRequestDao;
import mx.edu.utez.judicial.peritos.dao.PeritosDaos;
import mx.edu.utez.judicial.peritos.dao.SpecialtyCatalog;
import mx.edu.utez.judicial.peritos.model.AuditEntry;
import mx.edu.utez.judicial.peritos.model.ExpertRequest;
import mx.edu.utez.judicial.peritos.model.RequestAnnex;
import mx.edu.utez.judicial.peritos.model.RequestStatus;
import mx.edu.utez.judicial.peritos.model.RequestSubmission;
import mx.edu.utez.judicial.peritos.model.Subject;

public class RequestIntakeService {

    public static final Pattern CASE_FILE_NUMBER = Pattern.compile("DE-\\d{4}-\\d{2}-\\d{5}");
    public static final int MAX_JUSTIFICATION = 2000;
    public static final int MAX_KEY = 100;
    public static final int MAX_SOURCE_ID = 60;
    public static final int MAX_ANNEXES = 10;

    private final ExpertRequestDao requestDao;
    private final AssignmentService assignments;
    private final SpecialtyCatalog specialties;
    private final Path uploadDir;

    public RequestIntakeService() {
        this(PeritosDaos.requests(), new AssignmentService(), SpecialtyCatalog.getInstance(),
            ExpertDocumentService.defaultUploadDir());
    }

    public RequestIntakeService(ExpertRequestDao requestDao, AssignmentService assignments,
                                SpecialtyCatalog specialties, Path uploadDir) {
        this.requestDao = requestDao;
        this.assignments = assignments;
        this.specialties = specialties;
        this.uploadDir = uploadDir;
    }

    public record Intake(ExpertRequest request, boolean created, List<String> errors) {

        public Intake {
            errors = errors == null ? List.of() : List.copyOf(errors);
        }

        public boolean isAccepted() {
            return errors.isEmpty();
        }
    }

    public Intake receive(RequestSubmission submission, String system) throws IOException {
        List<String> errors = validate(submission);
        if (!errors.isEmpty()) {
            return new Intake(null, false, errors);
        }
        Optional<ExpertRequest> existing = requestDao.findByIdempotencyKey(submission.idempotencyKey().trim());
        if (existing.isPresent()) {
            return new Intake(existing.get(), false, List.of());
        }
        LocalDateTime now = LocalDateTime.now();
        ExpertRequest saved = requestDao.insert(new ExpertRequest(null, null, clean(submission.sourceRequestId()),
            submission.idempotencyKey().trim(), submission.caseFileNumber().trim(),
            Subject.valueOf(submission.subjectMatter().trim()), submission.specialty().trim(),
            submission.justification().trim(), RequestStatus.RECEIVED, null, hearingOf(submission), null, now,
            storeAnnexes(submission.annexes(), now)), AuditEntry.ACTOR_API_CLIENT, system);
        if (saved.getStatus() != RequestStatus.RECEIVED) {
            return new Intake(saved, false, List.of());
        }
        return new Intake(assignments.assignAutomatically(saved.getId()), true, List.of());
    }

    public Optional<ExpertRequest> findByFolio(String folio) {
        return requestDao.findByFolio(folio);
    }

    public List<String> validate(RequestSubmission submission) {
        List<String> errors = new ArrayList<>();
        if (submission == null) {
            return List.of("body: send a JSON object");
        }
        if (isBlank(submission.idempotencyKey())) {
            errors.add("idempotencyKey: is required");
        } else if (submission.idempotencyKey().trim().length() > MAX_KEY) {
            errors.add("idempotencyKey: use at most " + MAX_KEY + " characters");
        }
        if (!isBlank(submission.sourceRequestId()) && submission.sourceRequestId().trim().length() > MAX_SOURCE_ID) {
            errors.add("sourceRequestId: use at most " + MAX_SOURCE_ID + " characters");
        }
        if (isBlank(submission.caseFileNumber())
                || !CASE_FILE_NUMBER.matcher(submission.caseFileNumber().trim()).matches()) {
            errors.add("caseFileNumber: must look like DE-2026-12-00431");
        }
        if (!isSubject(submission.subjectMatter())) {
            errors.add("subjectMatter: must be CIV, FAM, MER or PEN");
        }
        if (isBlank(submission.specialty()) || !specialties.exists(submission.specialty().trim())) {
            errors.add("specialty: must be a specialty of the catalog");
        }
        if (isBlank(submission.justification())) {
            errors.add("justification: is required");
        } else if (submission.justification().trim().length() > MAX_JUSTIFICATION) {
            errors.add("justification: use at most " + MAX_JUSTIFICATION + " characters");
        }
        if (!isBlank(submission.nextHearingAt()) && hearingOf(submission) == null) {
            errors.add("nextHearingAt: must be a date and time in ISO 8601, for example 2026-12-15T10:00:00");
        }
        validateAnnexes(submission.annexes(), errors);
        return errors;
    }

    private void validateAnnexes(List<RequestSubmission.Annex> annexes, List<String> errors) {
        if (annexes.size() > MAX_ANNEXES) {
            errors.add("annexes: send at most " + MAX_ANNEXES + " files");
            return;
        }
        for (int i = 0; i < annexes.size(); i++) {
            String problem = problemWith(annexes.get(i));
            if (problem != null) {
                errors.add("annexes[" + i + "]: " + problem);
            }
        }
    }

    private static String problemWith(RequestSubmission.Annex annex) {
        if (annex == null || isBlank(annex.fileName())) {
            return "fileName is required";
        }
        if (!annex.fileName().trim().toLowerCase(Locale.ROOT).endsWith(".pdf")) {
            return "only PDF files are accepted";
        }
        byte[] data = decode(annex);
        if (data == null) {
            return "contentBase64 must be the file in Base64";
        }
        if (data.length > ExpertDocumentService.MAX_BYTES) {
            return "the file exceeds 10 MB";
        }
        if (data.length < 5 || !new String(data, 0, 5, StandardCharsets.ISO_8859_1).startsWith("%PDF")) {
            return "the file is not a valid PDF";
        }
        return null;
    }

    private List<RequestAnnex> storeAnnexes(List<RequestSubmission.Annex> annexes, LocalDateTime now)
            throws IOException {
        List<RequestAnnex> stored = new ArrayList<>();
        if (annexes.isEmpty()) {
            return stored;
        }
        Path folder = uploadDir.resolve("requests");
        Files.createDirectories(folder);
        for (RequestSubmission.Annex annex : annexes) {
            byte[] data = decode(annex);
            Path file = folder.resolve(UUID.randomUUID() + ".pdf");
            Files.write(file, data);
            stored.add(new RequestAnnex(null, null, baseName(annex.fileName()), data.length, file.toString(), now));
        }
        return stored;
    }

    private static byte[] decode(RequestSubmission.Annex annex) {
        if (isBlank(annex.contentBase64())) {
            return null;
        }
        try {
            return Base64.getMimeDecoder().decode(annex.contentBase64());
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    private static LocalDateTime hearingOf(RequestSubmission submission) {
        if (isBlank(submission.nextHearingAt())) {
            return null;
        }
        try {
            return LocalDateTime.parse(submission.nextHearingAt().trim());
        } catch (DateTimeParseException e) {
            return null;
        }
    }

    private static boolean isSubject(String code) {
        if (isBlank(code)) {
            return false;
        }
        for (Subject subject : Subject.values()) {
            if (subject.name().equals(code.trim())) {
                return true;
            }
        }
        return false;
    }

    private static String baseName(String fileName) {
        String name = fileName.trim();
        return name.substring(Math.max(name.lastIndexOf('/'), name.lastIndexOf('\\')) + 1);
    }

    private static String clean(String value) {
        return isBlank(value) ? null : value.trim();
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
