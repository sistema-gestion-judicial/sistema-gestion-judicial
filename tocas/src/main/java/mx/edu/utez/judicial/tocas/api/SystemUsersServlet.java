package mx.edu.utez.judicial.tocas.api;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import mx.edu.utez.judicial.tocas.db.TocasDaos;
import mx.edu.utez.judicial.tocas.domain.Domain;
import mx.edu.utez.judicial.tocas.domain.Domain.SessionUser;
import mx.edu.utez.judicial.tocas.domain.Domain.UserRow;
import mx.edu.utez.judicial.tocas.domain.TocasException;
import mx.edu.utez.judicial.tocas.service.PasswordHasher;

/**
 * Role ADMINISTRADOR. Users of the module under /api/v1/system/users:
 * GET [?role=] | GET /{id} | POST | PUT /{id} | PUT /{id}/password (reset) | DELETE /{id} (baja)
 */
@WebServlet("/api/v1/system/users/*")
public class SystemUsersServlet extends BaseApiServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        requireRole(req, Domain.ADMINISTRADOR);
        List<String> s = segments(req);
        if (s.isEmpty()) {
            String role = param(req, "role");
            if (role != null) oneOf(role, "role", Domain.ROLES.toArray(new String[0]));
            sendList(resp, TocasDaos.users().list(role));
        } else {
            send(resp, 200, find(idOf(s.get(0))));
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        SessionUser u = requireRole(req, Domain.ADMINISTRADOR);
        Map<String, Object> b = body(req);
        String role = oneOf(optStr(b, "role"), "role", Domain.ROLES.toArray(new String[0]));
        send(resp, 201, createUser(b, role, u));
    }

    @Override
    protected void doPut(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        SessionUser u = requireRole(req, Domain.ADMINISTRADOR);
        List<String> s = segments(req);
        if (s.isEmpty() || s.size() > 2) throw notFound();
        int id = idOf(s.get(0));
        if (s.size() == 1) {
            send(resp, 200, updateUser(body(req), id, null, u));
        } else if ("password".equals(s.get(1))) {
            UserRow target = find(id);
            String pw = optStr(body(req), "password");
            boolean generated = pw == null;
            if (generated) pw = generatePassword(); else checkPassword(pw);
            String salt = PasswordHasher.newSalt();
            TocasDaos.users().updatePassword(id, PasswordHasher.hash(pw, salt), salt, generated);
            TocasDaos.audit().log(u.id(), "RESTABLECER_CONTRASENA", "users", target.email());
            Map<String, Object> out = new LinkedHashMap<>();
            out.put("reset", true);
            if (generated) out.put("temporaryPassword", pw);
            send(resp, 200, out);
        } else {
            throw notFound();
        }
    }

    @Override
    protected void doDelete(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        SessionUser u = requireRole(req, Domain.ADMINISTRADOR);
        List<String> s = segments(req);
        if (s.size() != 1) throw notFound();
        send(resp, 200, updateUser(Map.of("active", false), idOf(s.get(0)), null, u));
    }

    private static UserRow find(int id) {
        return TocasDaos.users().findById(id).orElseThrow(() -> new TocasException(404, "USER_NOT_FOUND", "Usuario no encontrado."));
    }
}
