package mx.edu.utez.judicial.tocas.api;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import mx.edu.utez.judicial.tocas.db.TocasDaos;
import mx.edu.utez.judicial.tocas.domain.Domain;
import mx.edu.utez.judicial.tocas.domain.Domain.Sala;
import mx.edu.utez.judicial.tocas.domain.Domain.SessionUser;
import mx.edu.utez.judicial.tocas.domain.Domain.UserRow;
import mx.edu.utez.judicial.tocas.domain.TocasException;

/** Role ADMIN_TOCAS. CRUD of salas under /api/v1/admin/salas. */
@WebServlet("/api/v1/admin/salas/*")
public class AdminSalasServlet extends BaseApiServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        requireRole(req, Domain.ADMIN_TOCAS);
        List<String> s = segments(req);
        if (s.isEmpty()) {
            sendList(resp, TocasDaos.salas().list());
        } else {
            send(resp, 200, find(idOf(s.get(0))));
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        SessionUser u = requireRole(req, Domain.ADMIN_TOCAS);
        Map<String, Object> b = body(req);
        int id = TocasDaos.salas().insert(reqStr(b, "nombre"), optStr(b, "ubicacion"),
            oneOf(optStr(b, "materia"), "materia", "CIV", "FAM", "MER", "PEN"), titular(b), estado(b, "DISPONIBLE"), optDate(b, "fechaLibre"),
            distrito(b, "CVA"));
        TocasDaos.audit().log(u.id(), "CREAR_SALA", "salas", "id " + id + " · " + b.get("nombre"));
        send(resp, 201, find(id));
    }

    @Override
    protected void doPut(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        SessionUser u = requireRole(req, Domain.ADMIN_TOCAS);
        List<String> s = segments(req);
        if (s.size() != 1) throw notFound();
        int id = idOf(s.get(0));
        Sala cur = find(id);
        Map<String, Object> b = body(req);
        String nombre = b.containsKey("nombre") ? reqStr(b, "nombre") : cur.nombre();
        String ubicacion = b.containsKey("ubicacion") ? optStr(b, "ubicacion") : cur.ubicacion();
        String materia = b.containsKey("materia") ? oneOf(optStr(b, "materia"), "materia", "CIV", "FAM", "MER", "PEN") : cur.materia();
        Integer titular = b.containsKey("magistradoTitularId") ? titular(b) : cur.magistradoTitularId();
        String estado = b.containsKey("estado") ? estado(b, cur.estado()) : cur.estado();
        LocalDate libre = b.containsKey("fechaLibre") ? optDate(b, "fechaLibre") : cur.fechaLibre();
        String distrito = b.containsKey("distrito") ? distrito(b, cur.distrito()) : cur.distrito();
        TocasDaos.salas().update(id, nombre, ubicacion, materia, titular, estado, libre, distrito);
        TocasDaos.audit().log(u.id(), "ACTUALIZAR_SALA", "salas", "id " + id + " · " + nombre);
        send(resp, 200, find(id));
    }

    @Override
    protected void doDelete(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        SessionUser u = requireRole(req, Domain.ADMIN_TOCAS);
        List<String> s = segments(req);
        if (s.size() != 1) throw notFound();
        Sala cur = find(idOf(s.get(0)));
        TocasDaos.salas().delete(cur.id());
        TocasDaos.audit().log(u.id(), "ELIMINAR_SALA", "salas", "id " + cur.id() + " · " + cur.nombre());
        send(resp, 200, Map.of("deleted", true));
    }

    /** Code of the judicial district, as Oficialía registers them (CVA, YAU, JOJ, CUA...). */
    private static String distrito(Map<String, Object> b, String fallback) {
        String v = optStr(b, "distrito");
        if (v == null) return fallback;
        String code = v.trim().toUpperCase();
        if (!code.matches("[A-Z]{2,10}")) {
            throw new TocasException(422, "VALIDATION_ERROR", "distrito debe ser la clave del distrito judicial, por ejemplo CVA.");
        }
        return code;
    }

    private static Sala find(int id) {
        return TocasDaos.salas().findById(id).orElseThrow(() -> new TocasException(404, "SALA_NOT_FOUND", "La sala no existe."));
    }

    private static String estado(Map<String, Object> b, String def) {
        String v = optStr(b, "estado");
        return oneOf(v == null ? def : v, "estado", "DISPONIBLE", "OCUPADA");
    }

    /** magistradoTitularId must be an active MAGISTRADO (or null). */
    static Integer titular(Map<String, Object> b) {
        Integer id = optInt(b, "magistradoTitularId");
        if (id == null) return null;
        UserRow m = TocasDaos.users().findById(id).orElseThrow(() -> new TocasException(404, "USER_NOT_FOUND", "El magistrado no existe."));
        if (!Domain.MAGISTRADO.equals(m.role()) || !m.active()) {
            throw new TocasException(422, "INVALID_MAGISTRATE", "El titular debe ser un magistrado activo.");
        }
        return id;
    }
}
