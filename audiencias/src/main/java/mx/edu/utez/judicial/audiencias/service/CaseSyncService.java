package mx.edu.utez.judicial.audiencias.service;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.regex.Pattern;
import mx.edu.utez.judicial.audiencias.client.CaseFileClient;
import mx.edu.utez.judicial.audiencias.dao.DataAccessException;
import mx.edu.utez.judicial.audiencias.dao.cases.CaseDao;
import mx.edu.utez.judicial.audiencias.dao.desk.DeskDao;
import mx.edu.utez.judicial.audiencias.dao.hearing.HearingDao;
import mx.edu.utez.judicial.audiencias.model.Case;
import mx.edu.utez.judicial.audiencias.model.Desk;
import mx.edu.utez.judicial.audiencias.model.OficialiaCaseFile;
import mx.edu.utez.judicial.audiencias.model.hearing.Hearing;

/**
 * Pulls the case files Oficialía admitted and turns each new one into a case with a pending hearing.
 *
 * <p>The hearing starts without a date, on the desk Oficialía assigned and with that desk's lawyer; the
 * lawyer schedules it later. A case file whose desk is still pending in Oficialía, or whose desk does not
 * exist here, is left for the next run: nothing is saved for it. Running it again is safe: the case number
 * is unique, a known case is skipped, and a case that was saved without its hearing (a failure between
 * the two inserts) gets the hearing on the next run.
 */
public class CaseSyncService {

    private static final Logger LOG = Logger.getLogger(CaseSyncService.class.getName());

    /** YYYY/NNNNN/CC, the format of every case file number in Oficialía. */
    private static final Pattern CASE_FILE_NUMBER = Pattern.compile("\\d{4}/\\d{5}/\\d{2}");
    private static final Pattern COURT_CODE = Pattern.compile("\\d{2}");
    private static final int MAX_MATTER = 60;   // cases.matter VARCHAR(60), see V003

    /** What one run did. Case files that were skipped are counted by the reason. */
    public record SyncResult(int fetched, int created, int hearingsCreated, int alreadyKnown,
                             int waitingForDesk, int unknownDesk, int invalid, int failed) {
    }

    private final CaseFileClient client;
    private final CaseDao caseDao;
    private final HearingDao hearingDao;
    private final DeskDao deskDao;

    public CaseSyncService(CaseFileClient client, CaseDao caseDao, HearingDao hearingDao, DeskDao deskDao) {
        this.client = client;
        this.caseDao = caseDao;
        this.hearingDao = hearingDao;
        this.deskDao = deskDao;
    }

    /**
     * @param since first day to ask Oficialía for
     * @throws mx.edu.utez.judicial.audiencias.client.OficialiaUnavailableException when Oficialía fails; nothing
     *         is saved then
     */
    public synchronized SyncResult sync(LocalDate since) {
        List<OficialiaCaseFile> caseFiles = client.fetchAdmittedSince(since);
        int[] count = new int[7]; // created, hearings, known, waiting, unknownDesk, invalid, failed
        for (OficialiaCaseFile caseFile : caseFiles) {
            try {
                process(caseFile, count);
            } catch (DataAccessException e) {
                count[6]++;
                LOG.log(Level.WARNING, "Could not save the case file " + caseFile.caseFileNumber(), e);
            }
        }
        return new SyncResult(caseFiles.size(), count[0], count[1], count[2], count[3], count[4], count[5],
            count[6]);
    }

    private void process(OficialiaCaseFile file, int[] count) {
        if (!isValid(file)) {
            count[5]++;
            LOG.warning("Skipped a case file with unusable data: " + file);
            return;
        }
        Optional<Case> existing = caseDao.findByCaseNumber(file.caseFileNumber());
        if (existing.isPresent() && !hearingDao.findByCaseId(existing.get().getId()).isEmpty()) {
            count[2]++;
            return;
        }
        if (file.hearingDesk() == null) {
            count[3]++; // Oficialía still has to hear from its desk service; it shows up again next run
            return;
        }
        Optional<Desk> desk = findDesk(file);
        if (desk.isEmpty()) {
            count[4]++;
            LOG.warning("Case file " + file.caseFileNumber() + " went to \"" + file.hearingDesk()
                + "\" (court " + file.courtCode() + ", " + file.subjectMatter()
                + ") but no active desk here has that name; create it to receive the case");
            return;
        }
        int caseId;
        if (existing.isPresent()) {
            caseId = existing.get().getId();
        } else {
            caseId = caseDao.insert(new Case(file.caseFileNumber(), file.courtCode(), file.subjectMatter(),
                file.defendantName(), file.plaintiffName()));
            count[0]++;
        }
        hearingDao.insert(new Hearing(desk.get().getId(), caseId, desk.get().getUserId()));
        count[1]++;
    }

    private Optional<Desk> findDesk(OficialiaCaseFile file) {
        return deskDao.findActiveByCourtAndMatter(file.courtCode(), file.subjectMatter()).stream()
            .filter(desk -> desk.getDeskName() != null && desk.getDeskName().equalsIgnoreCase(file.hearingDesk()))
            .findFirst();
    }

    private static boolean isValid(OficialiaCaseFile file) {
        return file.caseFileNumber() != null && CASE_FILE_NUMBER.matcher(file.caseFileNumber()).matches()
            && file.courtCode() != null && COURT_CODE.matcher(file.courtCode()).matches()
            && file.subjectMatter() != null && file.subjectMatter().length() <= MAX_MATTER;
    }
}
