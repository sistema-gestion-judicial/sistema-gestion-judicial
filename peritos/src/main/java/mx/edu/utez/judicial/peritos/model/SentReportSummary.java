package mx.edu.utez.judicial.peritos.model;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public record SentReportSummary(int total, int year, long inYear, List<SubjectCount> subjects) {

    public record SubjectCount(Subject subject, long count) {

        public Subject getSubject() {
            return subject;
        }

        public long getCount() {
            return count;
        }
    }

    public static SentReportSummary of(List<SentReport> reports, LocalDate today) {
        long inYear = reports.stream()
            .filter(sent -> sent.report().getIssuedAt().getYear() == today.getYear())
            .count();
        Map<Subject, Long> bySubject = reports.stream()
            .collect(Collectors.groupingBy(sent -> sent.getRequest().getSubject(), Collectors.counting()));
        List<SubjectCount> subjects = bySubject.entrySet().stream()
            .map(entry -> new SubjectCount(entry.getKey(), entry.getValue()))
            .sorted(Comparator.comparingLong(SubjectCount::count).reversed()
                .thenComparing(count -> count.subject().ordinal()))
            .limit(3)
            .toList();
        return new SentReportSummary(reports.size(), today.getYear(), inYear, subjects);
    }

    public int getTotal() {
        return total;
    }

    public int getYear() {
        return year;
    }

    public long getInYear() {
        return inYear;
    }

    public List<SubjectCount> getSubjects() {
        return subjects;
    }
}
