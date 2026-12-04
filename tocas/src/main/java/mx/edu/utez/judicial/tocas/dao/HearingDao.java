package mx.edu.utez.judicial.tocas.dao;

import mx.edu.utez.judicial.tocas.dao.jdbc.JdbcLegacyStore;
import mx.edu.utez.judicial.tocas.db.Persistence;
import mx.edu.utez.judicial.tocas.model.Hearing;
import mx.edu.utez.judicial.tocas.model.HearingEntry;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Hybrid: MySQL when available, MemoryStore otherwise (see Persistence). */
public class HearingDao {

    public List<Hearing> findByAppeal(int appealId) {
        return Persistence.call(() -> JdbcLegacyStore.hearingsByAppeal(appealId), () -> {
            List<Hearing> result = new ArrayList<>();
            for (Hearing h : MemoryStore.get().hearings) {
                if (h.getAppealId() == appealId) result.add(h);
            }
            return result;
        });
    }

    /** Bulk read for list pages: hearings grouped by appeal id. */
    public Map<Integer, List<Hearing>> findByAppeals(List<Integer> appealIds) {
        return Persistence.call(() -> JdbcLegacyStore.hearingsByAppeals(appealIds), () -> {
            Set<Integer> wanted = new HashSet<>(appealIds);
            Map<Integer, List<Hearing>> out = new HashMap<>();
            for (Hearing h : MemoryStore.get().hearings) {
                if (wanted.contains(h.getAppealId())) out.computeIfAbsent(h.getAppealId(), k -> new ArrayList<>()).add(h);
            }
            return out;
        });
    }

    public List<Hearing> findByJudge(int judgeId) {
        return Persistence.call(() -> JdbcLegacyStore.hearingsByJudge(judgeId), () -> {
            List<Hearing> result = new ArrayList<>();
            for (Hearing h : MemoryStore.get().hearings) {
                if (h.getJudgeId() == judgeId) result.add(h);
            }
            return result;
        });
    }

    public Hearing findById(int id) {
        return Persistence.call(() -> JdbcLegacyStore.hearingById(id).orElse(null), () -> {
            for (Hearing h : MemoryStore.get().hearings) {
                if (h.getId() == id) return h;
            }
            return null;
        });
    }

    public HearingEntry addEntry(Hearing hearing, HearingEntry entry) {
        return Persistence.call(() -> JdbcLegacyStore.addEntry(hearing, entry), () -> {
            entry.setId(MemoryStore.get().entrySeq.incrementAndGet());
            entry.setHearingId(hearing.getId());
            hearing.getEntries().add(entry);
            return entry;
        });
    }

    public void save(Hearing hearing) {
        Persistence.run(() -> JdbcLegacyStore.saveHearing(hearing), () -> {
            List<Hearing> all = MemoryStore.get().hearings;
            int i = all.indexOf(hearing);
            if (i >= 0) all.set(i, hearing);
        });
    }

    public Hearing add(Hearing hearing) {
        return Persistence.call(() -> {
            JdbcLegacyStore.addHearing(hearing);
            return hearing;
        }, () -> {
            hearing.setId(MemoryStore.get().hearingSeq.incrementAndGet());
            MemoryStore.get().hearings.add(hearing);
            return hearing;
        });
    }
}
