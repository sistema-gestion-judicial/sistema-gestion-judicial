package mx.edu.utez.judicial.tocas.api;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import java.util.Map;
import mx.edu.utez.judicial.tocas.domain.Domain.Sala;
import org.junit.jupiter.api.Test;

class ChamberOptionsTest {

    private static final List<Sala> SALAS = List.of(
        sala(1, "Segunda Sala Civil", "CIV", "OCUPADA"),
        sala(2, "Primera Sala Familiar", "FAM", "DISPONIBLE"),
        sala(3, "Tercera Sala Civil", "CIV", "DISPONIBLE"),
        sala(4, "Cuarta Sala Civil", "CIV", "OCUPADA"));

    @Test
    void listsTheSalasOfTheSubjectMatterWithTheAvailableOnesFirst() {
        List<Map<String, Object>> options = ChamberOptions.of(SALAS, "CIV", null);

        assertEquals(List.of("3", "1", "4"), codes(options));
        assertEquals(true, options.get(0).get("available"));
        assertEquals(false, options.get(0).get("forewarned"));
    }

    @Test
    void putsTheForewarnedSalaFirstEvenWhenItIsBusy() {
        List<Map<String, Object>> options = ChamberOptions.of(SALAS, "CIV", 4);

        assertEquals(List.of("4", "3", "1"), codes(options));
        assertEquals(true, options.get(0).get("forewarned"));
    }

    @Test
    void keepsTheForewarnedSalaWhenItHearsAnotherSubjectMatter() {
        assertEquals(List.of("2"), codes(ChamberOptions.of(SALAS, null, 2)));
    }

    @Test
    void sendsTheCodeNameAndSeatOfEachSala() {
        Map<String, Object> option = ChamberOptions.of(SALAS, "FAM", null).get(0);

        assertEquals("2", option.get("code"));
        assertEquals("Primera Sala Familiar", option.get("name"));
        assertEquals("Edificio 2", option.get("seat"));
        assertEquals("FAM", option.get("subjectMatter"));
    }

    @Test
    void putsTheSalasOfTheDistrictOfTheCourtFirstAndThenTheNearest() {
        List<Sala> salas = List.of(
            sala(1, "Sala Civil de Cuernavaca", "CIV", "DISPONIBLE", "CVA"),
            sala(2, "Sala Civil de Jojutla", "CIV", "DISPONIBLE", "JOJ"),
            sala(3, "Sala Civil de Yautepec", "CIV", "OCUPADA", "YAU"),
            sala(4, "Sala Civil de Cuautla", "CIV", "OCUPADA", "CUA"));
        Map<String, Integer> fromCuautla = Map.of("YAU", 20, "CVA", 50, "JOJ", 65);

        List<Map<String, Object>> options = ChamberOptions.of(salas, "CIV", null, "CUA", fromCuautla);

        // Its own district even when busy, then by distance; availability only decides within a district
        assertEquals(List.of("4", "3", "1", "2"), codes(options));
        assertEquals("CUA", options.get(0).get("district"));
        assertEquals(0, options.get(0).get("distanceKm"));
        assertEquals(20, options.get(1).get("distanceKm"));
    }

    @Test
    void theForewarnedSalaStillGoesFirstAndAnUnknownDistrictLast() {
        List<Sala> salas = List.of(
            sala(1, "Sala de Cuautla", "FAM", "DISPONIBLE", "CUA"),
            sala(2, "Sala de un distrito nuevo", "FAM", "DISPONIBLE", "TET"),
            sala(3, "Sala de Cuernavaca", "FAM", "DISPONIBLE", "CVA"));

        List<Map<String, Object>> options = ChamberOptions.of(salas, "FAM", 3, "CUA", Map.of("CVA", 50));

        assertEquals(List.of("3", "1", "2"), codes(options));
        assertEquals(null, options.get(2).get("distanceKm"));
    }

    @Test
    void readsTheSubjectMatterAsOficialiaNamesIt() {
        assertEquals("CIV", ServiceAccess.materiaOrNull("Civil"));
        assertEquals("FAM", ServiceAccess.materiaOrNull("familiar"));
        assertEquals("FAM", ServiceAccess.materiaOrNull("FAM"));
        assertEquals("MER", ServiceAccess.materiaOrNull("Mercantil"));
        assertEquals("PEN", ServiceAccess.materiaOrNull("Penal"));
        assertEquals(null, ServiceAccess.materiaOrNull("Laboral"));
    }

    @Test
    void assignsTheSalaWithTheFewestActiveTocasWhateverItsSubjectMatter() {
        List<Sala> salas = List.of(withMagistrate(1, "CIV", "DISPONIBLE", 11), withMagistrate(2, "FAM", "OCUPADA", 12),
            withMagistrate(3, "PEN", "DISPONIBLE", 13), sala(4, "Sala sin titular", "MER", "DISPONIBLE"));

        List<Map<String, Object>> options = ChamberOptions.leastLoaded(salas, null, Map.of(1, 5, 2, 1, 3, 2));

        assertEquals(List.of("2"), codes(options));
        assertEquals(1, options.get(0).get("activeAppeals"));
    }

    @Test
    void breaksTiesWithTheAvailableSalaAndKeepsTheForewarnedOne() {
        List<Sala> salas = List.of(withMagistrate(1, "CIV", "OCUPADA", 11), withMagistrate(2, "FAM", "DISPONIBLE", 12));

        assertEquals(List.of("2"), codes(ChamberOptions.leastLoaded(salas, null, Map.of())));
        assertEquals(List.of("1"), codes(ChamberOptions.leastLoaded(salas, 1, Map.of(1, 9))));
    }

    @Test
    void usesASalaWithoutMagistrateOnlyWhenNoneHasOneAndNeverAnswersEmptyWhileThereAreSalas() {
        assertEquals(List.of("3"), codes(ChamberOptions.leastLoaded(SALAS, null, Map.of(1, 1, 2, 1, 4, 1))));
        assertEquals(List.of(), ChamberOptions.leastLoaded(List.of(), null, Map.of()));
    }

    private static Sala withMagistrate(int id, String materia, String estado, int magistrateId) {
        return new Sala(id, "Sala " + id, "Edificio " + id, materia, magistrateId, "Magistrado " + id, estado, null, "CVA");
    }

    private static Sala sala(int id, String name, String materia, String estado) {
        return sala(id, name, materia, estado, "CVA");
    }

    private static Sala sala(int id, String name, String materia, String estado, String distrito) {
        return new Sala(id, name, "Edificio " + id, materia, null, null, estado, null, distrito);
    }

    private static List<String> codes(List<Map<String, Object>> options) {
        return options.stream().map(option -> (String) option.get("code")).toList();
    }
}
