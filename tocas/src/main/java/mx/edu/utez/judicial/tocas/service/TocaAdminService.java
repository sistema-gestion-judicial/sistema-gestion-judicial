package mx.edu.utez.judicial.tocas.service;

import mx.edu.utez.judicial.tocas.db.TocasDaos;
import mx.edu.utez.judicial.tocas.domain.Domain.ReportRow;
import mx.edu.utez.judicial.tocas.domain.Domain.Toca;
import mx.edu.utez.judicial.tocas.domain.TocasException;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** What the administrator of Tocas consults about the tocas: the list, one toca and the workload per sala. */
public class TocaAdminService {

    public List<Toca> list(String estado, Integer salaId) {
        return TocasDaos.tocas().listAll(estado, salaId);
    }

    public Toca find(int id) {
        return TocasDaos.tocas().findById(id).orElseThrow(() -> new TocasException(404, "TOCA_NOT_FOUND", "La toca no existe."));
    }

    /** Carga de trabajo: tocas per sala and magistrate, with the totals. */
    public Map<String, Object> workloadReport() {
        List<ReportRow> rows = TocasDaos.tocas().report();
        Map<String, Object> totals = new LinkedHashMap<>();
        totals.put("total", rows.stream().mapToLong(ReportRow::total).sum());
        totals.put("nuevas", rows.stream().mapToLong(ReportRow::nuevas).sum());
        totals.put("proximas", rows.stream().mapToLong(ReportRow::proximas).sum());
        totals.put("concluidas", rows.stream().mapToLong(ReportRow::concluidas).sum());
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("generatedAt", LocalDateTime.now().withNano(0));
        out.put("rows", rows);
        out.put("totals", totals);
        return out;
    }
}
