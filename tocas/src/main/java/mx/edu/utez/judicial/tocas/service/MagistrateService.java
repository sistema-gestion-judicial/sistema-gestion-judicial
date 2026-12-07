package mx.edu.utez.judicial.tocas.service;

import mx.edu.utez.judicial.tocas.db.TocasDaos;
import mx.edu.utez.judicial.tocas.domain.Domain;
import mx.edu.utez.judicial.tocas.domain.Domain.Sala;
import mx.edu.utez.judicial.tocas.domain.Domain.SessionUser;
import mx.edu.utez.judicial.tocas.domain.Domain.UserRow;
import mx.edu.utez.judicial.tocas.domain.TocasException;

import java.util.List;
import java.util.Map;

/** Magistrados: register, consult, modify, deactivate and assign to a sala (administrator of Tocas). */
public class MagistrateService {
    private final AccountService accountService = new AccountService();
    private final SalaService salaService = new SalaService();
    private final AuditService auditService = new AuditService();

    public List<UserRow> list() {
        return TocasDaos.users().list(Domain.MAGISTRADO);
    }

    public UserRow find(int id) {
        UserRow m = TocasDaos.users().findById(id)
            .orElseThrow(() -> new TocasException(404, "USER_NOT_FOUND", "Magistrado no encontrado."));
        if (!Domain.MAGISTRADO.equals(m.role())) throw new TocasException(404, "USER_NOT_FOUND", "Magistrado no encontrado.");
        return m;
    }

    /** Registers a magistrate; without a password a temporary one is generated. */
    public Map<String, Object> register(SessionUser admin, String email, String fullName, String password) {
        return accountService.create(email, fullName, password, Domain.MAGISTRADO, admin);
    }

    /** Changes the data of a magistrate; a null value keeps the current one. active=false deactivates. */
    public UserRow update(SessionUser admin, int id, String email, String fullName, Boolean active) {
        return accountService.update(id, Domain.MAGISTRADO, email, fullName, active, admin);
    }

    /** Baja: the magistrate can no longer sign in and leaves their sala. */
    public UserRow deactivate(SessionUser admin, int id) {
        return update(admin, id, null, null, false);
    }

    /** Makes the magistrate the titular of the sala. */
    public Sala assignToSala(SessionUser admin, int magistrateId, int salaId) {
        UserRow m = find(magistrateId);
        if (!m.active()) throw new TocasException(422, "INVALID_MAGISTRATE", "El magistrado está dado de baja.");
        salaService.find(salaId);
        TocasDaos.salas().setTitular(salaId, magistrateId);
        auditService.log(admin.id(), "ASIGNAR_MAGISTRADO", "salas", "magistrado " + magistrateId + " → sala " + salaId);
        return salaService.find(salaId);
    }
}
