package mx.edu.utez.judicial.tocas.api;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;
import mx.edu.utez.judicial.tocas.db.TocasDaos;
import mx.edu.utez.judicial.tocas.domain.Domain;
import mx.edu.utez.judicial.tocas.domain.TocasException;
import mx.edu.utez.judicial.tocas.service.PasswordHasher;

/**
 * POST /api/v1/admins {fullName, email}, with X-Api-Key (TOCAS_API_KEY, the key Oficialía uses): the administrator
 * of the judicial body registers the administrator of Tocas (ADMIN_TOCAS), who then registers the salas and the
 * magistrates. The administrator of Tocas is not tied to a district. Answers 201 with a temporary password.
 */
@WebServlet("/api/v1/admins")
public class AdminProvisioningServlet extends BaseApiServlet {

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        ServiceAccess.checkApiKey(req);
        Map<String, Object> b = body(req);
        String email = email(b, "email");
        String name = reqStr(b, "fullName");
        if (TocasDaos.users().findCredentials(email).isPresent()) {
            throw new TocasException(409, "EMAIL_TAKEN", "Ya existe una cuenta con ese correo.");
        }
        String password = generatePassword();
        String salt = PasswordHasher.newSalt();
        int id = TocasDaos.users().insert(email, name, Domain.ADMIN_TOCAS, PasswordHasher.hash(password, salt), salt);
        TocasDaos.users().requirePasswordChange(id);
        TocasDaos.audit().log(null, "CREAR_USUARIO", "users",
            "id " + id + " · " + email + " · " + Domain.ADMIN_TOCAS + " · registrado desde Oficialía");
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("email", email);
        data.put("role", Domain.ADMIN_TOCAS);
        data.put("temporaryPassword", password);
        resp.setHeader("Cache-Control", "no-store");
        send(resp, 201, data);
    }
}
