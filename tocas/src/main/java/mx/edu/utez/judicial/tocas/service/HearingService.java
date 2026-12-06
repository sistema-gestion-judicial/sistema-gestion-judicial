package mx.edu.utez.judicial.tocas.service;

import mx.edu.utez.judicial.tocas.dao.AuditDao;
import mx.edu.utez.judicial.tocas.dao.HearingDao;
import mx.edu.utez.judicial.tocas.dao.ResolutionDao;
import mx.edu.utez.judicial.tocas.model.*;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Comparator;
import java.util.List;
import java.util.Set;

/** Hearings ("ponencias"): listing, scheduling and the agenda calendar. */
public class HearingService {
    private static final Set<String> TYPES = Set.of("FIRST", "SECOND", "THIRD", "ADDITIONAL");
    private static final LocalTime[] SLOTS = {
        LocalTime.of(10, 0), LocalTime.of(11, 30), LocalTime.of(9, 0), LocalTime.of(12, 30), LocalTime.of(13, 30)
    };
    private static final int MAX_PER_DAY = 3;

    private final HearingDao hearingDao = new HearingDao();
    private final ResolutionDao resolutionDao = new ResolutionDao();
    private final AuditDao auditDao = new AuditDao();
    private final AppealService appealService = new AppealService();
    private final NotificationService notificationService = new NotificationService();

    /** Suggested date/time/type for a new hearing. */
    public static class Proposal {
        private final LocalDate date;
        private final LocalTime time;
        private final String type;

        public Proposal(LocalDate date, LocalTime time, String type) {
            this.date = date;
            this.time = time;
            this.type = type;
        }

        public LocalDate getDate() { return date; }
        public LocalTime getTime() { return time; }
        public String getType() { return type; }
    }

    // A pending hearing is never closed by the calendar: only the magistrate concludes it (an overdue one shows "Atrasada").

    public List<Hearing> findByAppeal(User user, int appealId) {
        appealService.getOwned(user, appealId);
        List<Hearing> list = new ArrayList<>(hearingDao.findByAppeal(appealId));
        list.sort(Comparator.comparing(Hearing::getDate).thenComparing(Hearing::getTime));
        return list;
    }

    public Hearing nextUpcoming(List<Hearing> hearings) {
        Hearing best = null;
        for (Hearing h : hearings) {
            if (h.isUpcoming() && (best == null || h.getDate().isBefore(best.getDate()))) {
                best = h;
            }
        }
        return best;
    }

    private List<Hearing> byJudge(User user) {
        List<Hearing> list = new ArrayList<>(hearingDao.findByJudge(user.getId()));
        list.sort(Comparator.comparing(Hearing::getDate).thenComparing(Hearing::getTime));
        return list;
    }

    public List<Hearing> upcoming(User user, int limit) {
        List<Hearing> result = new ArrayList<>();
        for (Hearing h : byJudge(user)) {
            // overdue ones first (sorted by date), so they are not forgotten
            if (h.isUpcoming() && !isConcluded(h)) result.add(h);
            if (result.size() == limit) break;
        }
        return result;
    }

    public int countWithinDays(User user, int days) {
        LocalDate today = AppClock.today();
        LocalDate end = today.plusDays(days);
        int count = 0;
        for (Hearing h : byJudge(user)) {
            if (h.isUpcoming() && !h.getDate().isBefore(today) && !h.getDate().isAfter(end)) count++;
        }
        return count;
    }

    // ---------------------------------------------------------------- scheduling

    /** Next free slot according to the judge's workload (max 3 hearings per working day). */
    public Proposal propose(User user, int appealId) {
        appealService.getOwned(user, appealId);
        List<Hearing> mine = hearingDao.findByAppeal(appealId);
        LocalDate base = AppClock.today().plusDays(1);
        LocalDate candidate = base;
        for (Hearing h : mine) {
            if (h.getDate().plusDays(7).isAfter(candidate)) candidate = h.getDate().plusDays(7);
        }
        String nextType = nextType(mine);
        List<Hearing> judgeHearings = byJudge(user);
        for (int i = 0; i < 90; i++) {
            LocalDate day = candidate.plusDays(i);
            if (isWeekend(day)) continue;
            int count = 0;
            for (Hearing h : judgeHearings) {
                if (h.getDate().equals(day)) count++;
            }
            if (count >= MAX_PER_DAY) continue;
            for (LocalTime slot : SLOTS) {
                if (!hasConflict(judgeHearings, day, slot)) {
                    return new Proposal(day, slot, nextType);
                }
            }
        }
        return new Proposal(candidate, LocalTime.of(10, 0), nextType);
    }

    /** The hearing type follows from the appeal's previous hearings (1.ª, 2.ª, 3.ª, then additional sessions); it is not chosen by hand. */
    private static String nextType(List<Hearing> previous) {
        int ordinary = 0;
        for (Hearing h : previous) {
            if (!"ADDITIONAL".equals(h.getType())) ordinary++;
        }
        return ordinary == 0 ? "FIRST" : ordinary == 1 ? "SECOND" : ordinary == 2 ? "THIRD" : "ADDITIONAL";
    }

    public static final String SCHEDULING_LOCKED = "La resolución de la toca ya está finalizada o la toca está concluida: no se pueden agendar más ponencias.";

    /** No more hearings once the resolution is finalized or the appeal is concluded. */
    public boolean isSchedulingLocked(Appeal appeal) {
        if (appeal.isConcluded()) return true;
        Resolution r = resolutionDao.findByAppeal(appeal.getId());
        return r != null && r.isFinalized();
    }

    /** A new hearing can be scheduled only when the toca is open and has no hearing still pending. */
    public boolean canSchedule(Appeal appeal, List<Hearing> hearings) {
        return !isSchedulingLocked(appeal) && pendingHearing(hearings) == null;
    }

    /** The hearing that has not been concluded yet (even if its date passed), if any. */
    public static Hearing pendingHearing(List<Hearing> hearings) {
        Hearing best = null;
        for (Hearing h : hearings) {
            if (h.isUpcoming() && (best == null || h.getDate().isBefore(best.getDate()))) best = h;
        }
        return best;
    }

    /**
     * Stage of a toca, the same three values as the database (NUEVA / PROXIMA / CONCLUIDA):
     * NEW (received, no hearing yet) → UPCOMING (from its first scheduled hearing until it is concluded) → CONCLUDED.
     * Finishing a hearing or the resolution does not change it: only "Concluir toca" does.
     */
    public static String stageOf(Appeal appeal, List<Hearing> hearings, Resolution resolution) {
        if (appeal.isConcluded()) return "CONCLUDED";
        return hearings.isEmpty() ? "NEW" : "UPCOMING";
    }

    /** True when the magistrate concluded at least one hearing. */
    public static boolean hasFinishedHearing(List<Hearing> hearings) {
        for (Hearing h : hearings) {
            if (h.isDone()) return true;
        }
        return false;
    }

    public Hearing schedule(User user, int appealId, LocalDate date, LocalTime time, String type) {
        Appeal appeal = appealService.getOwned(user, appealId);
        if (isSchedulingLocked(appeal)) {
            throw new BusinessException(SCHEDULING_LOCKED);
        }
        if (date == null) throw new BusinessException("Seleccione una fecha válida.");
        if (time == null) throw new BusinessException("Seleccione una hora válida.");
        List<Hearing> existing = hearingDao.findByAppeal(appealId);
        Hearing pending = pendingHearing(existing);
        if (pending != null) {
            throw new BusinessException("La toca ya tiene la " + FormatUtils.hearingType(pending.getType()) + " pendiente para el "
                    + FormatUtils.dateNum(pending.getDate()) + ". Conclúyala o reprográmela antes de agendar otra.");
        }
        type = nextType(existing); // ignore any type sent by the form
        if (date.isBefore(AppClock.today())) throw new BusinessException("La fecha no puede ser anterior a hoy.");
        if (hasConflict(byJudge(user), date, time)) {
            throw new BusinessException("Ya tiene una ponencia agendada en esa fecha y hora.");
        }

        Hearing h = new Hearing();
        h.setAppealId(appealId);
        h.setJudgeId(user.getId());
        h.setDate(date);
        h.setTime(time);
        h.setType(type);
        h.setStatus("UPCOMING");
        h.setJudgeName(user.getFullName());
        h.setRoomName(user.getRoomName());
        h.setAutoAssigned(false);
        h.setAppeal(appeal);
        hearingDao.add(h);

        AuditEntry entry = new AuditEntry();
        entry.setAppealId(appealId);
        entry.setTimestamp(AppClock.now());
        entry.setUsername(user.getUsername());
        entry.setAction("Agendar ponencia");
        entry.setDetail(FormatUtils.hearingType(type) + " agendada al " + FormatUtils.dateNum(date));
        auditDao.add(entry);

        notificationService.add(user.getId(), appealId, "HEARING_SCHEDULED", "Ponencia agendada",
                "La ponencia de la toca " + appeal.getNumber() + " fue agendada para el " + FormatUtils.dateNum(date) + ".");
        return h;
    }

    /** Moves a pending hearing that has not started (no annotations) to a new date and time. */
    public Hearing reschedule(User user, int hearingId, LocalDate date, LocalTime time) {
        Hearing h = getOwned(user, hearingId);
        Appeal appeal = appealService.getOwned(user, h.getAppealId());
        if (appeal.isConcluded()) throw new BusinessException("La toca ya fue concluida.");
        if (!h.isUpcoming()) throw new BusinessException("Solo se puede reprogramar una ponencia pendiente.");
        if (!h.getEntries().isEmpty()) {
            throw new BusinessException("La ponencia ya tiene anotaciones: conclúyala y, si hace falta, agende otra.");
        }
        if (date == null) throw new BusinessException("Seleccione una fecha válida.");
        if (time == null) throw new BusinessException("Seleccione una hora válida.");
        if (date.isBefore(AppClock.today())) throw new BusinessException("La fecha no puede ser anterior a hoy.");
        if (date.equals(h.getDate()) && time.equals(h.getTime())) throw new BusinessException("Elija una fecha u hora distinta.");
        List<Hearing> others = new ArrayList<>(byJudge(user));
        others.removeIf(o -> o.getId() == h.getId());
        if (hasConflict(others, date, time)) throw new BusinessException("Ya tiene una ponencia agendada en esa fecha y hora.");
        String before = FormatUtils.dateNum(h.getDate()) + " " + FormatUtils.time12(h.getTime());
        h.setDate(date);
        h.setTime(time);
        hearingDao.save(h);
        log(user, h, "Reprogramar ponencia", FormatUtils.hearingType(h.getType()) + ": del " + before + " al "
                + FormatUtils.dateNum(date) + " " + FormatUtils.time12(time));
        notificationService.add(user.getId(), appeal.getId(), "HEARING_SCHEDULED", "Ponencia reprogramada",
                "La ponencia de la toca " + appeal.getNumber() + " se reprogramó para el " + FormatUtils.dateNum(date) + ".");
        return h;
    }

    /** Concluded hearings of the toca that still lack their signed record. */
    public static List<Hearing> missingSignedActs(List<Hearing> hearings, List<CaseDocument> docs) {
        List<Hearing> missing = new ArrayList<>();
        for (Hearing h : hearings) {
            if (!h.isDone()) continue;
            boolean found = false;
            for (CaseDocument d : docs) if (d.getHearingId() == h.getId()) found = true;
            if (!found) missing.add(h);
        }
        return missing;
    }

    private boolean hasConflict(List<Hearing> hearings, LocalDate date, LocalTime time) {
        for (Hearing h : hearings) {
            if (h.isUpcoming() && h.getDate().equals(date) && h.getTime().equals(time)) return true;
        }
        return false;
    }

    private boolean isWeekend(LocalDate d) {
        return d.getDayOfWeek() == DayOfWeek.SATURDAY || d.getDayOfWeek() == DayOfWeek.SUNDAY;
    }

    // ---------------------------------------------------------------- record of the hearing

    public static final Map<String, String> ENTRY_TYPES = new LinkedHashMap<>();
    static {
        ENTRY_TYPES.put("OBSERVATION", "Observación");
        ENTRY_TYPES.put("ATTENDANCE", "Asistencia");
        ENTRY_TYPES.put("EXPOSITION", "Exposición");
        ENTRY_TYPES.put("EVIDENCE", "Pruebas");
        ENTRY_TYPES.put("AGREEMENT", "Acuerdo");
    }

    /** Returns the hearing only when its appeal belongs to the user. */
    public Hearing getOwned(User user, int hearingId) {
        Hearing h = hearingDao.findById(hearingId);
        if (h == null) throw new NotFoundException("Ponencia no encontrada.");
        appealService.getOwned(user, h.getAppealId());
        return h;
    }

    public synchronized HearingEntry addEntry(User user, int hearingId, String type, String text) {
        Hearing h = getOwned(user, hearingId);
        if (h.isDone()) throw new BusinessException("La ponencia ya fue concluida. El registro no puede modificarse.");
        if (h.isBeforeItsDay()) {
            throw new BusinessException("La ponencia está programada para el " + FormatUtils.dateNum(h.getDate())
                + ". El registro se habilita ese día; si necesita celebrarla antes, reprográmela.");
        }
        // written with the rich text editor: only its formatting is kept; the limit counts the visible text
        String clean = RichText.sanitize(text == null ? "" : text);
        String plain = RichText.plain(clean);
        if (plain.isEmpty()) throw new BusinessException("Escriba lo que sucede en la ponencia antes de agregar la anotación.");
        if (plain.length() > 2000) throw new BusinessException("La anotación no puede exceder 2000 caracteres.");
        if (type == null || !ENTRY_TYPES.containsKey(type)) throw new BusinessException("Seleccione el tipo de anotación.");
        HearingEntry e = new HearingEntry();
        java.time.LocalDateTime ts = AppClock.now();
        if (!h.getEntries().isEmpty()) {
            java.time.LocalDateTime last = h.getEntries().get(h.getEntries().size() - 1).getTimestamp();
            if (!ts.isAfter(last)) ts = last.plusSeconds(1); // keeps the record chronological in the demo clock
        }
        e.setTimestamp(ts);
        e.setType(type);
        e.setText(clean);
        hearingDao.addEntry(h, e);
        if (h.getStartedAt() == null) {
            h.setStartedAt(e.getTimestamp());
            log(user, h, "Iniciar ponencia", FormatUtils.hearingType(h.getType()) + " iniciada");
        }
        log(user, h, "Agregar anotación", FormatUtils.hearingType(h.getType()) + " · " + ENTRY_TYPES.get(type) + ": "
                + (plain.length() > 120 ? plain.substring(0, 117) + "…" : plain));
        hearingDao.save(h);
        return e;
    }

    public synchronized Hearing finish(User user, int hearingId) {
        Hearing h = getOwned(user, hearingId);
        if (h.isDone()) throw new BusinessException("La ponencia ya fue concluida.");
        if (h.isBeforeItsDay()) throw new BusinessException("La ponencia se concluye a partir del " + FormatUtils.dateNum(h.getDate()) + ", el día programado.");
        if (h.getEntries().isEmpty()) throw new BusinessException("Agregue al menos una anotación antes de concluir la ponencia.");
        h.setStatus("DONE");
        h.setFinishedAt(AppClock.now());
        hearingDao.save(h);
        log(user, h, "Concluir ponencia", FormatUtils.hearingType(h.getType()) + " concluida con " + h.getEntries().size() + (h.getEntries().size() == 1 ? " anotación" : " anotaciones"));
        // reminder to find the toca again: the resolution is now the next step
        mx.edu.utez.judicial.tocas.model.Resolution r = resolutionDao.findByAppeal(h.getAppealId());
        if (r == null || !r.isFinalized()) {
            String number = h.getAppeal() != null ? h.getAppeal().getNumber() : "";
            notificationService.add(user.getId(), h.getAppealId(), "RESOLUTION_PENDING", "Ponencia concluida · falta la resolución",
                    "La toca " + number + " ya puede " + (r == null ? "redactar" : "finalizar") + " su resolución.");
        }
        return h;
    }

    // ---------------------------------------------------------------- signed hearing record (acta firmada)

    private final mx.edu.utez.judicial.tocas.dao.DocumentDao documentDao = new mx.edu.utez.judicial.tocas.dao.DocumentDao();
    private static final long MAX_ACT_BYTES = 20L * 1024 * 1024;
    private static final java.util.regex.Pattern PDF_PAGE = java.util.regex.Pattern.compile("/Type\\s*/Page(?![s])");

    /** The signed record already uploaded for this hearing, or null. */
    public CaseDocument signedAct(Hearing h, Appeal appeal) {
        for (CaseDocument d : documentDao.findByAppeal(appeal)) {
            if (d.getHearingId() == h.getId()) return d;
        }
        return null;
    }

    /** Uploads the printed, signed and sealed record of a concluded hearing; it joins the case file. */
    public void uploadSignedAct(User user, int hearingId, String fileName, java.io.InputStream in) throws java.io.IOException {
        Hearing h = getOwned(user, hearingId);
        Appeal appeal = appealService.getOwned(user, h.getAppealId());
        if (appeal.isConcluded()) throw new BusinessException("La toca ya fue concluida.");
        if (!h.isDone()) throw new BusinessException("Primero concluya la ponencia; después imprima el acta, fírmela y súbala.");
        if (signedAct(h, appeal) != null) throw new BusinessException("Ya se cargó el acta firmada de esta ponencia.");
        String clean = fileName == null ? "" : fileName.substring(Math.max(fileName.lastIndexOf('/'), fileName.lastIndexOf('\\')) + 1);
        if (!clean.toLowerCase().endsWith(".pdf")) throw new BusinessException("Solo se permiten archivos PDF.");
        byte[] data = in.readNBytes((int) MAX_ACT_BYTES + 1);
        if (data.length > MAX_ACT_BYTES) throw new BusinessException("El archivo excede el máximo de 20 MB.");
        if (data.length < 5 || !new String(data, 0, 5, java.nio.charset.StandardCharsets.ISO_8859_1).startsWith("%PDF")) {
            throw new BusinessException("El archivo no es un PDF válido.");
        }
        String rel = "hearing/" + h.getId() + "/" + java.util.UUID.randomUUID() + ".pdf";
        java.nio.file.Path file = AppConfig.uploadDir().resolve(rel);
        java.nio.file.Files.createDirectories(file.getParent());
        java.nio.file.Files.write(file, data);
        java.util.regex.Matcher m = PDF_PAGE.matcher(new String(data, java.nio.charset.StandardCharsets.ISO_8859_1));
        int pages = 0;
        while (m.find()) pages++;
        String title = "Acta firmada · " + FormatUtils.hearingType(h.getType()) + " (" + FormatUtils.dateNum(h.getDate()) + ")";
        documentDao.addSignedAct(appeal, h.getId(), title, Math.max(1, pages), rel, AppClock.today());
        log(user, h, "Subir acta firmada", "Cargó el acta firmada de la " + FormatUtils.hearingType(h.getType()) + ": " + clean);
    }

    /** Bytes of the signed record of a hearing. */
    public byte[] signedActBytes(User user, int hearingId) throws java.io.IOException {
        Hearing h = getOwned(user, hearingId);
        CaseDocument d = signedAct(h, appealService.getOwned(user, h.getAppealId()));
        if (d == null || d.getLocalFile() == null) throw new NotFoundException("No hay acta firmada.");
        java.nio.file.Path base = AppConfig.uploadDir().toAbsolutePath().normalize();
        java.nio.file.Path file = base.resolve(d.getLocalFile()).normalize();
        if (!file.startsWith(base) || !java.nio.file.Files.exists(file)) throw new NotFoundException("No se encontró el archivo del acta.");
        return java.nio.file.Files.readAllBytes(file);
    }

    private void log(User user, Hearing h, String action, String detail) {
        AuditEntry entry = new AuditEntry();
        entry.setAppealId(h.getAppealId());
        entry.setTimestamp(AppClock.now());
        entry.setUsername(user.getUsername());
        entry.setAction(action);
        entry.setDetail(detail);
        auditDao.add(entry);
    }

    /** "41 minutos (10:00 – 10:41)": from the scheduled time (or first annotation) to the last annotation. */
    public String durationText(Hearing h) {
        if (h.getEntries().isEmpty()) return "Sin anotaciones";
        java.time.LocalDateTime first = h.getEntries().get(0).getTimestamp();
        java.time.LocalDateTime last = h.getEntries().get(h.getEntries().size() - 1).getTimestamp();
        java.time.LocalDateTime start = java.time.LocalDateTime.of(h.getDate(), h.getTime());
        if (start.isAfter(first)) start = first;
        long minutes = Math.max(0, java.time.Duration.between(start, last).toMinutes());
        String span = " (" + String.format("%02d:%02d", start.getHour(), start.getMinute()) + " – " + String.format("%02d:%02d", last.getHour(), last.getMinute()) + ")";
        if (minutes < 1) return "Menos de 1 minuto" + span;
        if (minutes >= 60) return (minutes / 60) + " h " + String.format("%02d", minutes % 60) + " min" + span;
        return minutes + (minutes == 1 ? " minuto" : " minutos") + span;
    }

    /** Sample attendees: both parties plus the appellant's lawyer (name, role). */
    public List<String[]> attendees(Appeal appeal) {
        String[][] lawyers = {{"Lic. Marta Ruiz", "Abogada apelante"}, {"Lic. Héctor Beltrán", "Abogado apelante"},
                {"Lic. Sandra Olvera", "Abogada apelante"}, {"Lic. Pablo Cervantes", "Abogado apelante"}};
        List<String[]> list = new ArrayList<>();
        list.add(new String[]{appeal.getPlaintiff(), "Parte apelante"});
        list.add(new String[]{appeal.getDefendant(), "Parte apelada"});
        list.add(lawyers[appeal.getId() % lawyers.length]);
        return list;
    }

    public static String location(String room) {
        if (room == null) return "Edificio A, piso 1";
        return switch (room) {
            case "Primera Sala Civil" -> "Edificio A, piso 1";
            case "Segunda Sala Civil" -> "Edificio A, piso 2";
            case "Tercera Sala Civil" -> "Edificio B, piso 1";
            case "Sala Penal" -> "Edificio C, piso 3";
            default -> "Edificio A, piso 1";
        };
    }

    // ---------------------------------------------------------------- agenda

    /**
     * True when the hearing is over for the agenda: the hearing was finished (or its day passed) or its toca is concluded.
     * It stays on the calendar in green but can no longer be selected or opened from it.
     */
    public static boolean isConcluded(Hearing h) {
        return h.isDone() || (h.getAppeal() != null && h.getAppeal().isConcluded());
    }

    /** True when the day has at least one hearing of a toca that is still open (only those days can be selected). */
    public boolean hasOpenHearing(User user, LocalDate date) {
        for (Hearing h : onDate(user, date)) if (!isConcluded(h)) return true;
        return false;
    }

    public List<Hearing> onDate(User user, LocalDate date) {
        List<Hearing> result = new ArrayList<>();
        for (Hearing h : byJudge(user)) {
            if (h.getDate().equals(date)) result.add(h);
        }
        return result;
    }

    /** Whole weeks (Monday first) covering the month. */
    public List<CalendarDay> month(User user, LocalDate firstOfMonth, LocalDate selected) {
        LocalDate today = AppClock.today();
        List<Hearing> all = byJudge(user);
        LocalDate start = firstOfMonth.minusDays(firstOfMonth.getDayOfWeek().getValue() - 1L);
        LocalDate last = firstOfMonth.withDayOfMonth(firstOfMonth.lengthOfMonth());
        LocalDate end = last.plusDays(7L - last.getDayOfWeek().getValue());
        List<CalendarDay> days = new ArrayList<>();
        for (LocalDate d = start; !d.isAfter(end); d = d.plusDays(1)) {
            CalendarDay cell = new CalendarDay();
            cell.setDate(d);
            cell.setInMonth(d.getMonth() == firstOfMonth.getMonth());
            cell.setToday(d.equals(today));
            cell.setSelected(d.equals(selected));
            // Próxima while a hearing of the day is still pending; Concluida once all of them were finished
            // (or their tocas concluded). A concluded day is shown but cannot be selected or opened.
            boolean open = false;
            int count = 0;
            for (Hearing h : all) {
                if (!h.getDate().equals(d)) continue;
                count++;
                if (!isConcluded(h)) open = true;
            }
            cell.setCount(count);
            cell.setState(!cell.isInMonth() || count == 0 ? "" : open ? "UPCOMING" : "CONCLUDED");
            if (!open) cell.setSelected(false);
            days.add(cell);
        }
        return days;
    }

    /** Dates (day numbers) with hearings in a month, e.g. [3, 5, 9]. */
    public List<Integer> daysWithHearings(User user, LocalDate firstOfMonth) {
        List<Integer> days = new ArrayList<>();
        for (Hearing h : byJudge(user)) {
            if (h.getDate().getYear() == firstOfMonth.getYear() && h.getDate().getMonth() == firstOfMonth.getMonth()
                    && !days.contains(h.getDate().getDayOfMonth())) {
                days.add(h.getDate().getDayOfMonth());
            }
        }
        return days;
    }

    public int countInMonth(User user, LocalDate firstOfMonth) {
        int count = 0;
        for (Hearing h : byJudge(user)) {
            if (h.getDate().getYear() == firstOfMonth.getYear() && h.getDate().getMonth() == firstOfMonth.getMonth()) count++;
        }
        return count;
    }

    /** "3, 5 y 9" */
    public static String joinDays(List<Integer> days) {
        if (days.isEmpty()) return "";
        if (days.size() == 1) return String.valueOf(days.get(0));
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < days.size() - 1; i++) {
            if (i > 0) sb.append(", ");
            sb.append(days.get(i));
        }
        return sb + " y " + days.get(days.size() - 1);
    }
}
