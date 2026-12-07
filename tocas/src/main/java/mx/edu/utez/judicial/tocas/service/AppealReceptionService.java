package mx.edu.utez.judicial.tocas.service;

import mx.edu.utez.judicial.tocas.db.TocasDaos;
import mx.edu.utez.judicial.tocas.domain.Domain.NewDocument;
import mx.edu.utez.judicial.tocas.domain.Domain.NewToca;
import mx.edu.utez.judicial.tocas.domain.Domain.Sala;
import mx.edu.utez.judicial.tocas.domain.Domain.Toca;
import mx.edu.utez.judicial.tocas.domain.TocasException;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Reception of the case files that Oficialía de Partes turns to second instance, and the automatic assignment of
 * the sala: the forewarned one (it already heard the case file) or the one with the fewest active tocas of the
 * state, whatever the subject matter or the district. A case file is never turned away while a sala exists.
 */
public class AppealReceptionService {

    /** The sala GET /api/v1/chambers offers Oficialía for this case file (empty only when there is no sala). */
    public List<Map<String, Object>> chamberOffer(String caseFileNumber) {
        Integer forewarned = caseFileNumber == null ? null
            : TocasDaos.tocas().salaOfExpediente(caseFileNumber).orElse(null);
        return ChamberOptions.leastLoaded(TocasDaos.salas().list(), forewarned, TocasDaos.tocas().activeCountBySala());
    }

    /**
     * Opens the toca of a case file. salaId is the sala Oficialía chose from {@link #chamberOffer}; when it is
     * null or no longer exists the automatic assignment picks one. The toca goes to the titular of that sala.
     */
    public Toca receive(String caseFileNumber, String materia, String juzgado, String actor, String demandado,
                        LocalDate receivedDate, Integer salaId, List<NewDocument> documents) {
        if (TocasDaos.tocas().existsExpediente(caseFileNumber)) {
            throw new TocasException(409, "TOCA_ALREADY_RECEIVED", "El expediente " + caseFileNumber + " ya fue recibido.");
        }
        Sala sala = assignSala(caseFileNumber, salaId);
        LocalDate received = receivedDate == null ? LocalDate.now() : receivedDate;
        return TocasDaos.tocas().receive(new NewToca(caseFileNumber, materia, juzgado, actor, demandado, sala.id(),
            sala.magistradoTitularId(), received), documents);
    }

    private Sala assignSala(String caseFileNumber, Integer salaId) {
        Optional<Sala> chosen = salaId == null ? Optional.empty() : TocasDaos.salas().findById(salaId);
        if (chosen.isEmpty()) {
            Integer forewarned = TocasDaos.tocas().salaOfExpediente(caseFileNumber).orElse(null);
            chosen = ChamberOptions.pick(TocasDaos.salas().list(), forewarned, TocasDaos.tocas().activeCountBySala());
        }
        return chosen.orElseThrow(() -> new TocasException(422, "NO_SALA_FOR_SUBJECT_MATTER", "Tocas aún no tiene salas registradas."));
    }
}
