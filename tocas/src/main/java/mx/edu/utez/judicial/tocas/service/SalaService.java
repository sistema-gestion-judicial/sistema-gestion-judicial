package mx.edu.utez.judicial.tocas.service;

import mx.edu.utez.judicial.tocas.db.TocasDaos;
import mx.edu.utez.judicial.tocas.domain.Domain;
import mx.edu.utez.judicial.tocas.domain.Domain.Sala;
import mx.edu.utez.judicial.tocas.domain.Domain.SessionUser;
import mx.edu.utez.judicial.tocas.domain.Domain.UserRow;
import mx.edu.utez.judicial.tocas.domain.TocasException;

import java.time.LocalDate;
import java.util.List;

/** Salas: register, consult, modify and deactivate (administrator of Tocas). A sala has a single titular. */
public class SalaService {
    private final AuditService auditService = new AuditService();

    public List<Sala> list() {
        return TocasDaos.salas().list();
    }

    public Sala find(int id) {
        return TocasDaos.salas().findById(id)
            .orElseThrow(() -> new TocasException(404, "SALA_NOT_FOUND", "La sala no existe."));
    }

    public Sala register(SessionUser admin, String nombre, String ubicacion, String materia, Integer titularId,
                         String estado, LocalDate fechaLibre, String distrito) {
        checkTitular(titularId);
        int id = TocasDaos.salas().insert(nombre, ubicacion, materia, titularId, estado, fechaLibre, distrito(distrito));
        auditService.log(admin.id(), "CREAR_SALA", "salas", "id " + id + " · " + nombre);
        return find(id);
    }

    /** Saves the sala with these values (the caller passes the current ones for what does not change). */
    public Sala update(SessionUser admin, int id, String nombre, String ubicacion, String materia, Integer titularId,
                       String estado, LocalDate fechaLibre, String distrito) {
        find(id);
        checkTitular(titularId);
        TocasDaos.salas().update(id, nombre, ubicacion, materia, titularId, estado, fechaLibre, distrito(distrito));
        auditService.log(admin.id(), "ACTUALIZAR_SALA", "salas", "id " + id + " · " + nombre);
        return find(id);
    }

    /** Baja de la sala. */
    public void delete(SessionUser admin, int id) {
        Sala cur = find(id);
        TocasDaos.salas().delete(cur.id());
        auditService.log(admin.id(), "ELIMINAR_SALA", "salas", "id " + cur.id() + " · " + cur.nombre());
    }

    /** The titular must be an active magistrate (or none). */
    private static void checkTitular(Integer titularId) {
        if (titularId == null) return;
        UserRow m = TocasDaos.users().findById(titularId)
            .orElseThrow(() -> new TocasException(404, "USER_NOT_FOUND", "El magistrado no existe."));
        if (!Domain.MAGISTRADO.equals(m.role()) || !m.active()) {
            throw new TocasException(422, "INVALID_MAGISTRATE", "El titular debe ser un magistrado activo.");
        }
    }

    /** Code of the judicial district, as Oficialía registers them (CVA, YAU, JOJ, CUA...). */
    private static String distrito(String value) {
        String code = value.trim().toUpperCase();
        if (!code.matches("[A-Z]{2,10}")) {
            throw new TocasException(422, "VALIDATION_ERROR", "distrito debe ser la clave del distrito judicial, por ejemplo CVA.");
        }
        return code;
    }
}
