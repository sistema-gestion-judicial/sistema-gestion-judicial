package mx.edu.utez.judicial.oficialia.model;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * The numbers the judicial body gives, both counted per court and year:
 * the folio of a request while it is not ruled, OF-AAAA-JJ-NNNNN, and the case file it opens once admissible,
 * DE-AAAA-JJ-NNNNN (AAAA the year, JJ the court number, NNNNN the consecutive of that court in that year).
 */
public final class CaseNumbers {

    public static final Pattern FOLIO = Pattern.compile("OF-(\\d{4})-(\\d{2})-(\\d{5})");
    public static final Pattern CASE_FILE = Pattern.compile("DE-(\\d{4})-(\\d{2})-(\\d{5})");
    /** For messages: what a valid case file number looks like. */
    public static final String CASE_FILE_EXAMPLE = "DE-2026-12-00432";

    private CaseNumbers() {
    }

    public static String folio(int year, String courtCode, int sequence) {
        return String.format("OF-%d-%s-%05d", year, courtCode, sequence);
    }

    public static String caseFile(int year, String courtCode, int sequence) {
        return String.format("DE-%d-%s-%05d", year, courtCode, sequence);
    }

    /** The parts of a folio or case file number: year, court and consecutive; null when it is neither. */
    public static Parts parse(String number) {
        if (number == null) {
            return null;
        }
        Matcher matcher = FOLIO.matcher(number);
        if (!matcher.matches()) {
            matcher = CASE_FILE.matcher(number);
            if (!matcher.matches()) {
                return null;
            }
        }
        return new Parts(Integer.parseInt(matcher.group(1)), matcher.group(2), Integer.parseInt(matcher.group(3)));
    }

    public record Parts(int year, String courtCode, int sequence) {
    }
}
