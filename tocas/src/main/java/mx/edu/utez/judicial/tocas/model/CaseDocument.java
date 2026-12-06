package mx.edu.utez.judicial.tocas.model;

import java.time.LocalDate;

public class CaseDocument {
    private int id;
    private int appealId;
    private String name;
    private int pages;
    private LocalDate date;
    private String instance;
    private String court;
    /** Link to the real PDF sent by Oficialía (http/https only); null for the sample documents. */
    private String url;

    /** Signed hearing record uploaded by the magistrate: the hearing id (0 for any other document). */
    private int hearingId;
    /** That upload's file, relative to the upload dir (never shown, the PDF is served by /tocas/hearing/act). */
    private String localFile;

    public int getHearingId() { return hearingId; }
    public void setHearingId(int hearingId) { this.hearingId = hearingId; }
    public String getLocalFile() { return localFile; }
    public void setLocalFile(String localFile) { this.localFile = localFile; }
    public boolean isSignedAct() { return hearingId > 0; }

    public String getUrl() { return url; }
    public void setUrl(String url) { this.url = url; }

    public CaseDocument() {}

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public int getAppealId() { return appealId; }
    public void setAppealId(int appealId) { this.appealId = appealId; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public int getPages() { return pages; }
    public void setPages(int pages) { this.pages = pages; }
    public LocalDate getDate() { return date; }
    public void setDate(LocalDate date) { this.date = date; }
    public String getInstance() { return instance; }
    public void setInstance(String instance) { this.instance = instance; }
    public String getCourt() { return court; }
    public void setCourt(String court) { this.court = court; }
}
