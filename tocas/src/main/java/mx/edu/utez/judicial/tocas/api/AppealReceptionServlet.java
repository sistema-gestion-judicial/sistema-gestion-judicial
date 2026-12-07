package mx.edu.utez.judicial.tocas.api;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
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
 * The sala comes as salaId or as the chamberCode of GET /api/v1/chambers; without either, the automatic assignment
 * (fewest active tocas of the state, see ChamberOptions.leastLoaded). A case file already received answers 409 TOCA_ALREADY_RECEIVED, so a retry never opens two tocas.
 */
@WebServlet("/api/v1/appeals")
public class AppealReceptionServlet extends BaseApiServlet {
    private static final Pattern CASE_NUMBER = Pattern.compile("^DE-\\d{4}-\\d{2}-\\d{5}$");

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        ServiceAccess.checkApiKey(req);
        Map<String, Object> b = body(req);
        String expediente = reqStr(b, "caseFileNumber");
        if (!CASE_NUMBER.matcher(expediente).matches()) {
            throw new TocasException(400, "INVALID_CASE_FILE_NUMBER", "El número de expediente debe tener el formato DE-AAAA-JJ-NNNNN.");
        }
        String materia = materia(reqStr(b, "subjectMatter"));
        Map<String, Object> court = nested(b, "court");
        String juzgado = court.get("name") != null ? String.valueOf(court.get("name"))
            : court.get("code") != null ? "Juzgado " + court.get("code") : null;
        if (juzgado == null) throw new TocasException(400, "VALIDATION_ERROR", "El campo 'court' (name o code) es obligatorio.");
        String actor = partyName(optionalNested(b, "plaintiff"));
        String demandado = partyName(optionalNested(b, "defendant"));
        LocalDate recibido = optDate(b, "receivedDate");
        if (recibido == null) recibido = LocalDate.now();

        if (TocasDaos.tocas().existsExpediente(expediente)) {
            throw new TocasException(409, "TOCA_ALREADY_RECEIVED", "El expediente " + expediente + " ya fue recibido.");
        }
        Sala sala;
        Integer salaId = optInt(b, "salaId");
        if (salaId == null && optStr(b, "chamberCode") != null) {
            // Oficialía sends the code that GET /api/v1/chambers gave it
            try {
                salaId = Integer.valueOf(optStr(b, "chamberCode"));
            } catch (NumberFormatException e) {
                throw invalid("chamberCode");
            }
        }
        // The sala GET /api/v1/chambers offered (the automatic one); without it, or when it no longer exists, the
        // automatic assignment is made here: the forewarned sala or the one with the fewest active tocas of the state,
        // whatever the subject matter or the district. A case file is never turned away for want of a sala of its matter.
        Optional<Sala> chosen = salaId == null ? Optional.empty() : TocasDaos.salas().findById(salaId);
        if (chosen.isEmpty()) {
            Integer forewarned = TocasDaos.tocas().salaOfExpediente(expediente).orElse(null);
            chosen = ChamberOptions.pick(TocasDaos.salas().list(), forewarned, TocasDaos.tocas().activeCountBySala());
        }
        sala = chosen.orElseThrow(() -> new TocasException(422, "NO_SALA_FOR_SUBJECT_MATTER", "Tocas aún no tiene salas registradas."));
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


    private static String materia(String v) {
        String materia = ServiceAccess.materiaOrNull(v);
        if (materia == null) {
            throw new TocasException(422, "UNSUPPORTED_SUBJECT_MATTER", "La materia debe ser Civil, Familiar, Mercantil o Penal.");
        }
        return materia;
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> nested(Map<String, Object> b, String key) {
        Object v = b.get(key);
        if (v instanceof Map<?, ?> m) return (Map<String, Object>) m;
        throw new TocasException(400, "VALIDATION_ERROR", "El campo '" + key + "' es obligatorio.");
    }

    /** The parties may come without a name (anonymous plaintiff, unknown defendant) or not come at all. */
    @SuppressWarnings("unchecked")
    private static Map<String, Object> optionalNested(Map<String, Object> b, String key) {
        return b.get(key) instanceof Map<?, ?> m ? (Map<String, Object>) m : Map.of();
    }

    private static String partyName(Map<String, Object> party) {
        String name = optStr(party, "name");
        return name == null ? "No identificado" : name;
    }
}
