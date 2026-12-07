package mx.edu.utez.judicial.tocas.service;

import mx.edu.utez.judicial.tocas.dao.jdbc.JdbcLegacyStore;
import mx.edu.utez.judicial.tocas.db.TocasDaos;
import mx.edu.utez.judicial.tocas.domain.Domain.AuditRow;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Bitácora: records what each account does and gives the general log of the administrator. */
public class AuditService {
    private static final Pattern FOLIO = Pattern.compile("T-\\d{6}/\\d{4}");

    /** Writes one row in audit_log; userId is null when another system made the change. */
    public void log(Integer userId, String action, String entity, String detail) {
        TocasDaos.audit().log(userId, action, entity, detail);
    }

    /**
     * Bitácora general: the system log (accounts, salas, receptions, configuration) together with the trail of
     * every toca (hearings, calendar changes, resolutions, closings), newest first.
     */
    public List<Map<String, Object>> generalLog() {
        List<Map<String, Object>> all = new ArrayList<>();
        for (AuditRow a : TocasDaos.audit().list(null, null, null, 1000, 0)) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("fechaHora", a.fechaHora() == null ? null : a.fechaHora().toString());
            m.put("userEmail", a.userEmail());
            m.put("accion", a.accion());
            m.put("entidad", a.entidad());
            Matcher f = FOLIO.matcher(a.detalle() == null ? "" : a.detalle());
            m.put("toca", f.find() ? f.group() : null);
            m.put("detalle", a.detalle());
            all.add(m);
        }
        try {
            all.addAll(JdbcLegacyStore.appealAuditAll(1000));
        } catch (RuntimeException e) {
            // the toca trail is optional here: the system log is still shown
        }
        all.sort((x, y) -> String.valueOf(y.get("fechaHora")).compareTo(String.valueOf(x.get("fechaHora"))));
        return all.size() > 1500 ? all.subList(0, 1500) : all;
    }
}
