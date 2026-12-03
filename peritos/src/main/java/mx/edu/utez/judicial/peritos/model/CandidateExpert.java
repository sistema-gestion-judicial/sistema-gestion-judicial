package mx.edu.utez.judicial.peritos.model;

public class CandidateExpert {

    private final Expert expert;
    private final int activeCases;
    private final boolean matchesSpecialty;

    public CandidateExpert(Expert expert, int activeCases, boolean matchesSpecialty) {
        this.expert = expert;
        this.activeCases = activeCases;
        this.matchesSpecialty = matchesSpecialty;
    }

    public Expert getExpert() {
        return expert;
    }

    public int getActiveCases() {
        return activeCases;
    }

    public boolean isMatchesSpecialty() {
        return matchesSpecialty;
    }
}
