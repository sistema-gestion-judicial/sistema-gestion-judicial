package mx.edu.utez.judicial.peritos.model;

public record SentReport(ExpertCase item, ExpertReport report) {

    public ExpertRequest getRequest() {
        return item.request();
    }

    public ExpertReport getReport() {
        return report;
    }
}
