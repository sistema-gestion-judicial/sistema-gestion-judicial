package mx.edu.utez.judicial.peritos.model;

public class ReportForm {

    private String methodology = "";
    private String answers = "";
    private String conclusion = "";

    public static ReportForm of(ExpertReport report) {
        ReportForm form = new ReportForm();
        form.setMethodology(report.getMethodology());
        form.setAnswers(report.getAnswers());
        form.setConclusion(report.getConclusion());
        return form;
    }

    public String getMethodology() {
        return methodology;
    }

    public void setMethodology(String methodology) {
        this.methodology = clean(methodology);
    }

    public String getAnswers() {
        return answers;
    }

    public void setAnswers(String answers) {
        this.answers = clean(answers);
    }

    public String getConclusion() {
        return conclusion;
    }

    public void setConclusion(String conclusion) {
        this.conclusion = clean(conclusion);
    }

    private static String clean(String value) {
        return value == null ? "" : value.strip();
    }
}
