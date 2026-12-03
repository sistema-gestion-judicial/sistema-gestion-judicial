package mx.edu.utez.judicial.tocas.api;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import mx.edu.utez.judicial.tocas.db.TocasDaos;
import mx.edu.utez.judicial.tocas.domain.Domain;

/** Role ADMINISTRADOR. GET /api/v1/system/audit-log[?accion=&entidad=&userId=&limit=&offset=] */
@WebServlet("/api/v1/system/audit-log")
public class AuditLogServlet extends BaseApiServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        requireRole(req, Domain.ADMINISTRADOR);
        String user = param(req, "userId");
        String limit = param(req, "limit");
        String offset = param(req, "offset");
        int lim = limit == null ? 100 : Math.max(1, Math.min(500, idOf(limit)));
        int off = offset == null ? 0 : Math.max(0, idOf(offset));
        sendList(resp, TocasDaos.audit().list(param(req, "accion"), param(req, "entidad"),
            user == null ? null : idOf(user), lim, off));
    }
}
