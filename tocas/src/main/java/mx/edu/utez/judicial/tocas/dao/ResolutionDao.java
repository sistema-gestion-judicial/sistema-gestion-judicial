package mx.edu.utez.judicial.tocas.dao;

import mx.edu.utez.judicial.tocas.dao.jdbc.JdbcLegacyStore;
import mx.edu.utez.judicial.tocas.db.Persistence;
import mx.edu.utez.judicial.tocas.model.Resolution;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Hybrid: MySQL when available, MemoryStore otherwise (see Persistence). */
public class ResolutionDao {

    public Resolution findByAppeal(int appealId) {
        return Persistence.call(() -> JdbcLegacyStore.resolutionByAppeal(appealId).orElse(null),
            () -> MemoryStore.get().resolutions.get(appealId));
    }

    /** Bulk read for list pages: resolutions by appeal id. */
    public Map<Integer, Resolution> findByAppeals(List<Integer> appealIds) {
        return Persistence.call(() -> JdbcLegacyStore.resolutionsByAppeals(appealIds), () -> {
            Map<Integer, Resolution> out = new HashMap<>();
            for (Integer id : appealIds) {
                Resolution r = MemoryStore.get().resolutions.get(id);
                if (r != null) out.put(id, r);
            }
            return out;
        });
    }

    public void save(Resolution resolution) {
        Persistence.run(() -> JdbcLegacyStore.saveResolution(resolution),
            () -> MemoryStore.get().resolutions.put(resolution.getAppealId(), resolution));
    }
}
