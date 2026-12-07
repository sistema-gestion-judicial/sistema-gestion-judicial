package mx.edu.utez.judicial.oficialia.model;

/**
 * Active lawsuit registered in any court of the state, used to detect duplicates.
 */
public class ActiveDemand {

    private final String courtName;
    private final String matter;
    private final String instance;
    private final String plaintiffId;
    private final String defendantId;
    private final String folio;

    public ActiveDemand(String courtName, String matter, String instance, String plaintiffId,
            String defendantId) {
        this(courtName, matter, instance, plaintiffId, defendantId, null);
    }

    /**
     * @param folio the folio of a request of this system, or null for a lawsuit of another court
     */
    public ActiveDemand(String courtName, String matter, String instance, String plaintiffId,
            String defendantId, String folio) {
        this.folio = folio;
        this.courtName = courtName;
        this.matter = matter;
        this.instance = instance;
        this.plaintiffId = plaintiffId;
        this.defendantId = defendantId;
    }

    public String getCourtName() {
        return courtName;
    }

    public String getMatter() {
        return matter;
    }

    public String getInstance() {
        return instance;
    }

    public String getPlaintiffId() {
        return plaintiffId;
    }

    public String getDefendantId() {
        return defendantId;
    }

    /** Folio of the request in this system; null for a lawsuit of another court. */
    public String getFolio() {
        return folio;
    }
}
