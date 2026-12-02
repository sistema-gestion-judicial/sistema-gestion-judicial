package mx.edu.utez.judicial.oficialia.service;

import java.util.Comparator;
import java.util.List;
import mx.edu.utez.judicial.oficialia.dao.CatalogDao;
import mx.edu.utez.judicial.oficialia.dao.DemandRequestDao;
import mx.edu.utez.judicial.oficialia.dao.OficialiaDaos;
import mx.edu.utez.judicial.oficialia.exception.AccessDeniedException;
import mx.edu.utez.judicial.oficialia.exception.NotFoundException;
import mx.edu.utez.judicial.oficialia.model.DemandRequest;
import mx.edu.utez.judicial.oficialia.model.DemandRequestFilter;
import mx.edu.utez.judicial.oficialia.model.ResultPage;
import mx.edu.utez.judicial.oficialia.model.SubjectMatter;

/**
 * Queries the demand requests of the user's court (RF 3.2 and 3.3).
 * A user only sees the requests of their own court.
 */
public class DemandRequestService {

    public static final int PAGE_SIZE = 10;

    private final DemandRequestDao demandRequestDao;
    private final CatalogDao catalogDao;

    public DemandRequestService() {
        this(OficialiaDaos.demandRequests());
    }

    public DemandRequestService(DemandRequestDao demandRequestDao) {
        this(demandRequestDao, OficialiaDaos.catalogs());
    }

    public DemandRequestService(DemandRequestDao demandRequestDao, CatalogDao catalogDao) {
        this.demandRequestDao = demandRequestDao;
        this.catalogDao = catalogDao;
    }

    /**
     * One page of the requests of the user's court that pass the filter, newest folio first (DFR 3.2). The
     * search never leaves that court.
     */
    public ResultPage<DemandRequest> search(String courtName, DemandRequestFilter filter, int page) {
        List<DemandRequest> found = demandRequestDao.findByCourt(courtName).stream()
                .filter(filter::matches)
                .sorted(Comparator.comparing(DemandRequest::getFolio).reversed())
                .toList();
        return ResultPage.of(found, page, PAGE_SIZE);
    }

    /** Every subject matter of the catalog, also the inactive ones, since old requests may have them. */
    public List<String> subjectMatterNames() {
        return catalogDao.findSubjectMatters().stream().map(SubjectMatter::getName).sorted().toList();
    }

    /**
     * Returns a request of the user's court.
     *
     * @throws NotFoundException when no request has that folio
     * @throws AccessDeniedException when the request belongs to another court
     */
    public DemandRequest getForCourt(String folio, String courtName) {
        DemandRequest request = demandRequestDao.findByFolio(folio)
                .orElseThrow(() -> new NotFoundException("No existe una solicitud con el folio indicado."));
        if (!request.getCourtName().equals(courtName)) {
            throw new AccessDeniedException(
                    "No tiene permiso para consultar solicitudes de otro juzgado.");
        }
        return request;
    }
}
