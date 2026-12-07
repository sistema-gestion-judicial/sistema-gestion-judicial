package mx.edu.utez.judicial.tocas.api;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class ServiceAccessTest {

    @Test
    void readsTheSubjectMatterAsOficialiaNamesIt() {
        assertEquals("CIV", ServiceAccess.materiaOrNull("Civil"));
        assertEquals("FAM", ServiceAccess.materiaOrNull("familiar"));
        assertEquals("FAM", ServiceAccess.materiaOrNull("FAM"));
        assertEquals("MER", ServiceAccess.materiaOrNull("Mercantil"));
        assertEquals("PEN", ServiceAccess.materiaOrNull("Penal"));
        assertEquals(null, ServiceAccess.materiaOrNull("Laboral"));
    }
}
