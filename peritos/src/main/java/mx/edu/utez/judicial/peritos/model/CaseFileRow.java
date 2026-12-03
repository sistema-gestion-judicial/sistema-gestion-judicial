package mx.edu.utez.judicial.peritos.model;

import mx.edu.utez.judicial.peritos.client.CaseFileSource;
import mx.edu.utez.judicial.peritos.client.OficialiaCaseFile;

public class CaseFileRow {

    private final RequestRow latest;
    private final CaseFileSource caseFiles;

    public CaseFileRow(RequestRow latest, CaseFileSource caseFiles) {
        this.latest = latest;
        this.caseFiles = caseFiles;
    }

    public String getCaseFileNumber() {
        return latest.getRequest().getCaseFileNumber();
    }

    public RequestRow getLatest() {
        return latest;
    }

    public String getCourtName() {
        return caseFiles.find(getCaseFileNumber()).map(OficialiaCaseFile::getCourtName).orElse(null);
    }
}
