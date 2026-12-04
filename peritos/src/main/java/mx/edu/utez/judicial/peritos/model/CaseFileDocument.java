package mx.edu.utez.judicial.peritos.model;

public class CaseFileDocument {

    private final RequestAnnex annex;
    private final String folio;
    private final int pages;

    public CaseFileDocument(RequestAnnex annex, String folio, int pages) {
        this.annex = annex;
        this.folio = folio;
        this.pages = pages;
    }

    public RequestAnnex getAnnex() {
        return annex;
    }

    public String getFolio() {
        return folio;
    }

    public int getPages() {
        return pages;
    }

    public String getTitle() {
        String name = annex.getFileName();
        return name.toLowerCase().endsWith(".pdf") ? name.substring(0, name.length() - 4) : name;
    }

    public String getPagesText() {
        if (pages <= 0) {
            return annex.getSizeText();
        }
        return pages == 1 ? "1 página" : pages + " páginas";
    }

    public String getOrigin() {
        return "Anexo de la solicitud " + folio;
    }

    public String getDateText() {
        return annex.getUploadedAt().format(java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy"));
    }
}
