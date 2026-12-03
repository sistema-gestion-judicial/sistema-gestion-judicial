package mx.edu.utez.judicial.peritos.dao;

import java.util.List;
import mx.edu.utez.judicial.peritos.model.AuditEntry;

public interface AuditLogDao {

    List<AuditEntry> findAll();
}
