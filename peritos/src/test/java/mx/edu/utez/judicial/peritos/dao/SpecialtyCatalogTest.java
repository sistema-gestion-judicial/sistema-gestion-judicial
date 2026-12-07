package mx.edu.utez.judicial.peritos.dao;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class SpecialtyCatalogTest {

    private final SpecialtyCatalog catalog = SpecialtyCatalog.getInstance();

    @Test
    void readsTheFourBranchesOfTheOfficialList() {
        assertEquals(4, catalog.findAll().size());
        assertEquals(460, catalog.findAll().stream().mapToInt(branch -> branch.getSpecialties().size()).sum());
    }

    @Test
    void knowsWhichSpecialtiesBelongToTheCatalog() {
        assertTrue(catalog.exists("Arquitectura"));
        assertFalse(catalog.exists("Astrologia"));
        assertFalse(catalog.exists("Dos mil veinticuatro. - doy fe."));
        assertFalse(catalog.exists(null));
    }
}
