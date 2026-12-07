package mx.edu.utez.judicial.tocas.service;

import mx.edu.utez.judicial.tocas.db.Persistence;
import mx.edu.utez.judicial.tocas.db.TocasDaos;

/** Whether the database answers and which persistence the screens are using (MySQL or the RAM backup). */
public class HealthService {

    /** UP, DOWN or NOT_CONFIGURED. */
    public String databaseStatus() {
        return TocasDaos.configured()
            .map(db -> TocasDaos.isReady() && db.isReachable() ? "UP" : "DOWN")
            .orElse("NOT_CONFIGURED");
    }

    public boolean usesMySql() {
        return Persistence.isMySql();
    }
}
