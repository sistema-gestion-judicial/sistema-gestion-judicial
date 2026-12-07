package mx.edu.utez.judicial.tocas.api;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import mx.edu.utez.judicial.tocas.domain.Domain;
import mx.edu.utez.judicial.tocas.domain.Domain.Sala;
import mx.edu.utez.judicial.tocas.domain.Domain.SessionUser;
import mx.edu.utez.judicial.tocas.service.SalaService;

import java.io.IOException;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/** Role ADMIN_TOCAS. CRUD of salas under /api/v1/admin/salas. */
@WebServlet("/api/v1/admin/salas/*")
public class AdminSalasServlet extends BaseApiServlet {
    private final SalaService salaService = new SalaService();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        requireRole(req, Domain.ADMIN_TOCAS);
        List<String> s = segments(req);
        if (s.isEmpty()) {
            sendList(resp, salaService.list());
        } else {
            send(resp, 200, salaService.find(idOf(s.get(0))));
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        SessionUser u = requireRole(req, Domain.ADMIN_TOCAS);
        Map<String, Object> b = body(req);
        Sala sala = salaService.register(u, reqStr(b, "nombre"), optStr(b, "ubicacion"), materia(b),
            optInt(b, "magistradoTitularId"), estado(b, "DISPONIBLE"), optDate(b, "fechaLibre"), distrito(b, "CVA"));
        send(resp, 201, sala);
    }

    @Override
    protected void doPut(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        SessionUser u = requireRole(req, Domain.ADMIN_TOCAS);
        List<String> s = segments(req);
        if (s.size() != 1) throw notFound();
        Sala cur = salaService.find(idOf(s.get(0)));
        Map<String, Object> b = body(req);
        String nombre = b.containsKey("nombre") ? reqStr(b, "nombre") : cur.nombre();
        String ubicacion = b.containsKey("ubicacion") ? optStr(b, "ubicacion") : cur.ubicacion();
        String materia = b.containsKey("materia") ? materia(b) : cur.materia();
        Integer titular = b.containsKey("magistradoTitularId") ? optInt(b, "magistradoTitularId") : cur.magistradoTitularId();
        String estado = b.containsKey("estado") ? estado(b, cur.estado()) : cur.estado();
        LocalDate libre = b.containsKey("fechaLibre") ? optDate(b, "fechaLibre") : cur.fechaLibre();
        String distrito = b.containsKey("distrito") ? distrito(b, cur.distrito()) : cur.distrito();
        send(resp, 200, salaService.update(u, cur.id(), nombre, ubicacion, materia, titular, estado, libre, distrito));
    }

    @Override
    protected void doDelete(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        SessionUser u = requireRole(req, Domain.ADMIN_TOCAS);
        List<String> s = segments(req);
        if (s.size() != 1) throw notFound();
        salaService.delete(u, idOf(s.get(0)));
        send(resp, 200, Map.of("deleted", true));
    }

    private static String materia(Map<String, Object> b) {
        return oneOf(optStr(b, "materia"), "materia", "CIV", "FAM", "MER", "PEN");
    }

    private static String estado(Map<String, Object> b, String def) {
        String v = optStr(b, "estado");
        return oneOf(v == null ? def : v, "estado", "DISPONIBLE", "OCUPADA");
    }

    private static String distrito(Map<String, Object> b, String fallback) {
        String v = optStr(b, "distrito");
        return v == null ? fallback : v;
    }
}
