package mx.edu.utez.judicial.tocas.service;

import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import mx.edu.utez.judicial.tocas.domain.Domain.Sala;

/**
 * The salas Oficialía may send a case file to, as GET /api/v1/chambers lists them.
 *
 * <p>GET /api/v1/chambers offers only {@link #leastLoaded} (automatic assignment by workload). The list below is
 * the earlier offer by subject matter and district, kept for reference.
 *
 * <p>The forewarned sala (the one that already heard an appeal of the same case file) comes first and is marked,
 * because it must hear the case file again. The rest are the salas of the subject matter: first the ones of the
 * district of the court, then the nearest districts, and within a district the available ones first. A district
 * with no known distance goes last.
 */
final class ChamberOptions {

    private ChamberOptions() {
    }

    /**
     * Automatic assignment: the single sala a new toca goes to. The forewarned sala when there is one (it must hear
     * the case file again); otherwise the sala of the whole state with the fewest active tocas, whatever its subject
     * matter or district, among the ones with a magistrate (any sala when none has one). Ties go to the available
     * sala, then to the oldest. Empty only when there is no sala at all, so a case file is never turned away.
     */
    static List<Map<String, Object>> leastLoaded(List<Sala> salas, Integer forewarnedSalaId, Map<Integer, Integer> activeTocas) {
        return pick(salas, forewarnedSalaId, activeTocas)
            .map(sala -> {
                Map<String, Object> json = toJson(sala, Objects.equals(sala.id(), forewarnedSalaId), null, 0);
                json.put("activeAppeals", activeTocas.getOrDefault(sala.id(), 0));
                return List.of(json);
            })
            .orElse(List.of());
    }

    /** The sala chosen by {@link #leastLoaded}. */
    static java.util.Optional<Sala> pick(List<Sala> salas, Integer forewarnedSalaId, Map<Integer, Integer> activeTocas) {
        java.util.Optional<Sala> forewarned = salas.stream().filter(sala -> Objects.equals(sala.id(), forewarnedSalaId)).findFirst();
        if (forewarned.isPresent()) {
            return forewarned;
        }
        boolean anyWithMagistrate = salas.stream().anyMatch(sala -> sala.magistradoTitularId() != null);
        return salas.stream()
            .filter(sala -> !anyWithMagistrate || sala.magistradoTitularId() != null)
            .min(Comparator.comparing((Sala sala) -> activeTocas.getOrDefault(sala.id(), 0))
                .thenComparing(sala -> !"DISPONIBLE".equals(sala.estado()))
                .thenComparing(Sala::id));
    }

    static List<Map<String, Object>> of(List<Sala> salas, String materia, Integer forewarnedSalaId) {
        return of(salas, materia, forewarnedSalaId, null, Map.of());
    }

    /**
     * @param distrito  district of the court that sends the case file; null when Oficialía did not say
     * @param distances road km from that district to the others
     */
    static List<Map<String, Object>> of(List<Sala> salas, String materia, Integer forewarnedSalaId, String distrito,
                                        Map<String, Integer> distances) {
        return salas.stream()
            .filter(sala -> Objects.equals(sala.id(), forewarnedSalaId) || sala.materia().equals(materia))
            .sorted(Comparator.comparing((Sala sala) -> !Objects.equals(sala.id(), forewarnedSalaId))
                .thenComparing(sala -> distance(sala, distrito, distances))
                .thenComparing(sala -> !"DISPONIBLE".equals(sala.estado()))
                .thenComparing(Sala::id))
            .map(sala -> toJson(sala, Objects.equals(sala.id(), forewarnedSalaId), distrito,
                distance(sala, distrito, distances)))
            .toList();
    }

    private static int distance(Sala sala, String distrito, Map<String, Integer> distances) {
        if (distrito == null) {
            return 0;
        }
        if (distrito.equals(sala.distrito())) {
            return 0;
        }
        return distances.getOrDefault(sala.distrito(), Integer.MAX_VALUE);
    }

    private static Map<String, Object> toJson(Sala sala, boolean forewarned, String distrito, int km) {
        Map<String, Object> json = new LinkedHashMap<>();
        json.put("code", String.valueOf(sala.id()));
        json.put("name", sala.nombre());
        json.put("seat", sala.ubicacion());
        json.put("subjectMatter", sala.materia());
        json.put("available", "DISPONIBLE".equals(sala.estado()));
        json.put("forewarned", forewarned);
        json.put("district", sala.distrito());
        json.put("distanceKm", distrito == null || km == Integer.MAX_VALUE ? null : km);
        return json;
    }
}
