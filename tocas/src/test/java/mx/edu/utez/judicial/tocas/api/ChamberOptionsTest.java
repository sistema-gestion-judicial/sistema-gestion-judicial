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
    void readsTheSubjectMatterAsOficialiaNamesIt() {
        assertEquals("CIV", ServiceAccess.materiaOrNull("Civil"));
        assertEquals("FAM", ServiceAccess.materiaOrNull("familiar"));
        assertEquals("FAM", ServiceAccess.materiaOrNull("FAM"));
        assertEquals(null, ServiceAccess.materiaOrNull("Penal"));
    }

    private static Sala sala(int id, String name, String materia, String estado) {
        return new Sala(id, name, "Edificio " + id, materia, null, null, estado, null);
    }

    private static List<String> codes(List<Map<String, Object>> options) {
        return options.stream().map(option -> (String) option.get("code")).toList();
    }
}
