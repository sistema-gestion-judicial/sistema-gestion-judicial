package mx.edu.utez.judicial.peritos.model;

public class RequestRow {

    private final ExpertRequest request;
    private final Expert expert;

    public RequestRow(ExpertRequest request, Expert expert) {
        this.request = request;
        this.expert = expert;
    }

    public ExpertRequest getRequest() {
        return request;
    }

    public Expert getExpert() {
        return expert;
    }

    public String getExpertName() {
        return expert == null ? null : expert.getFullName();
    }
}
