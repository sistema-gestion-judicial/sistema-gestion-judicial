package mx.edu.utez.judicial.tocas.api;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import mx.edu.utez.judicial.tocas.domain.Domain;
import mx.edu.utez.judicial.tocas.service.AccountService;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * POST /api/v1/admins {fullName, email}, with X-Api-Key (TOCAS_API_KEY, the key Oficialía uses): the administrator
 * of the judicial body registers the administrator of Tocas (ADMIN_TOCAS), who then registers the salas and the
 * magistrates. The administrator of Tocas is not tied to a district. Answers 201 with a temporary password.
 */
@WebServlet("/api/v1/admins")
public class AdminProvisioningServlet extends BaseApiServlet {
    private final AccountService accountService = new AccountService();

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        ServiceAccess.checkApiKey(req);
        Map<String, Object> b = body(req);
        String email = email(b, "email");
        String password = accountService.provisionAdmin(email, reqStr(b, "fullName"));
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("email", email);
        data.put("role", Domain.ADMIN_TOCAS);
        data.put("temporaryPassword", password);
        resp.setHeader("Cache-Control", "no-store");
        send(resp, 201, data);
    }
}
