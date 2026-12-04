package mx.edu.utez.judicial.tocas.api;

import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import mx.edu.utez.judicial.tocas.domain.Domain.Sala;

/**
 * The salas Oficialía may send a case file to, as GET /api/v1/chambers lists them.
 *
 * <p>The forewarned sala (the one that already heard an appeal of the same case file) comes first and is marked,
 * because it must hear the case file again. The rest are the salas of the subject matter: first the ones of the
 * district of the court, then the nearest districts, and within a district the available ones first. A district
 * with no known distance goes last.
 */
final class ChamberOptions {

    private ChamberOptions() {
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
