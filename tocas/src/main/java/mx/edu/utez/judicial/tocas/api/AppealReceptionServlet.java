package mx.edu.utez.judicial.tocas.api;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Pattern;
import mx.edu.utez.judicial.tocas.db.TocasDaos;
import mx.edu.utez.judicial.tocas.domain.Domain.NewDocument;
import mx.edu.utez.judicial.tocas.domain.Domain.NewToca;
import mx.edu.utez.judicial.tocas.domain.Domain.Sala;
import mx.edu.utez.judicial.tocas.domain.Domain.Toca;
import mx.edu.utez.judicial.tocas.domain.TocasException;

/**
 * Receives a case file (shape of CaseFile in contracts/oficialia.yaml) sent to Segunda Instancia.
 * POST /api/v1/appeals, header X-Api-Key checked against TOCAS_API_KEY (when that variable is set).
 */
@WebServlet("/api/v1/appeals")
public class AppealReceptionServlet extends BaseApiServlet {
    private static final Pattern CASE_NUMBER = Pattern.compile("^\\d{4}/\\d{5}/\\d{2}$");

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        checkApiKey(req);
        Map<String, Object> b = body(req);
        String expediente = reqStr(b, "caseFileNumber");
        if (!CASE_NUMBER.matcher(expediente).matches()) {
            throw new TocasException(400, "INVALID_CASE_FILE_NUMBER", "El número de expediente debe tener el formato AAAA/NNNNN/JJ.");
        }
        String materia = materia(reqStr(b, "subjectMatter"));
        Map<String, Object> court = nested(b, "court");
        String juzgado = court.get("name") != null ? String.valueOf(court.get("name"))
            : court.get("code") != null ? "Juzgado " + court.get("code") : null;
        if (juzgado == null) throw new TocasException(400, "VALIDATION_ERROR", "El campo 'court' (name o code) es obligatorio.");
        String actor = partyName(nested(b, "plaintiff"));
        String demandado = partyName(nested(b, "defendant"));
        LocalDate recibido = optDate(b, "receivedDate");
        if (recibido == null) recibido = LocalDate.now();

        if (TocasDaos.tocas().existsExpediente(expediente)) {
            throw new TocasException(409, "TOCA_ALREADY_RECEIVED", "El expediente " + expediente + " ya fue recibido.");
        }
        Sala sala;
        Integer salaId = optInt(b, "salaId");
        if (salaId != null) {
            sala = TocasDaos.salas().findById(salaId).orElseThrow(() -> new TocasException(404, "SALA_NOT_FOUND", "La sala no existe."));
        } else {
            Optional<Sala> auto = TocasDaos.salas().findForMateria(materia);
            sala = auto.orElseThrow(() -> new TocasException(422, "NO_SALA_FOR_SUBJECT_MATTER", "No hay una sala registrada para la materia " + materia + "."));
        }
        List<NewDocument> docs = new ArrayList<>();
        if (b.get("documents") instanceof List<?> list) {
            for (Object o : list) {
                if (!(o instanceof Map<?, ?> raw)) throw invalid("documents");
                @SuppressWarnings("unchecked")
                Map<String, Object> d = (Map<String, Object>) raw;
                Integer pages = optInt(d, "pages");
                docs.add(new NewDocument(oneOf(optStr(d, "instance"), "documents.instance", "PRIMERA_INSTANCIA", "SEGUNDA_INSTANCIA"),
                    reqStr(d, "title"), pages == null ? 0 : pages, optStr(d, "url"), optDate(d, "date")));
            }
        }
        Toca toca = TocasDaos.tocas().receive(new NewToca(expediente, materia, juzgado, actor, demandado, sala.id(),
            sala.magistradoTitularId(), recibido), docs);
        send(resp, 201, toca);
    }

    private static void checkApiKey(HttpServletRequest req) {
        String expected = System.getenv("TOCAS_API_KEY");
        if (expected == null || expected.isBlank()) {
            LOG.warning("TOCAS_API_KEY no está configurada: POST /api/v1/appeals acepta cualquier cliente (solo desarrollo).");
            return;
        }
        String given = req.getHeader("X-Api-Key");
        if (given == null || !MessageDigest.isEqual(given.getBytes(StandardCharsets.UTF_8), expected.trim().getBytes(StandardCharsets.UTF_8))) {
            throw new TocasException(401, "INVALID_CREDENTIALS", "Falta la clave X-Api-Key o no es válida.");
        }
    }

    private static String materia(String v) {
        String n = v.trim().toUpperCase();
        if (n.equals("CIV") || n.equals("CIVIL")) return "CIV";
        if (n.equals("FAM") || n.equals("FAMILIAR")) return "FAM";
        throw new TocasException(422, "UNSUPPORTED_SUBJECT_MATTER", "Segunda instancia solo atiende las materias CIV y FAM.");
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> nested(Map<String, Object> b, String key) {
        Object v = b.get(key);
        if (v instanceof Map<?, ?> m) return (Map<String, Object>) m;
        throw new TocasException(400, "VALIDATION_ERROR", "El campo '" + key + "' es obligatorio.");
    }

    private static String partyName(Map<String, Object> party) {
        String name = optStr(party, "name");
        return name == null ? "No identificado" : name;
    }
}
