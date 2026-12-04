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
 * because it must hear the case file again. The rest are the salas of the subject matter, available ones first.
 * Salas have no judicial district yet, so they cannot be ordered by distance to the court.
 */
final class ChamberOptions {

    private ChamberOptions() {
    }

    static List<Map<String, Object>> of(List<Sala> salas, String materia, Integer forewarnedSalaId) {
        return salas.stream()
            .filter(sala -> Objects.equals(sala.id(), forewarnedSalaId) || sala.materia().equals(materia))
            .sorted(Comparator.comparing((Sala sala) -> !Objects.equals(sala.id(), forewarnedSalaId))
                .thenComparing(sala -> !"DISPONIBLE".equals(sala.estado()))
                .thenComparing(Sala::id))
            .map(sala -> toJson(sala, Objects.equals(sala.id(), forewarnedSalaId)))
            .toList();
    }

    private static Map<String, Object> toJson(Sala sala, boolean forewarned) {
        Map<String, Object> json = new LinkedHashMap<>();
        json.put("code", String.valueOf(sala.id()));
        json.put("name", sala.nombre());
        json.put("seat", sala.ubicacion());
        json.put("subjectMatter", sala.materia());
        json.put("available", "DISPONIBLE".equals(sala.estado()));
        json.put("forewarned", forewarned);
        return json;
    }
}
