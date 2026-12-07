package mx.edu.utez.judicial.oficialia.model;

/**
 * How much work one Oficial de Partes did in their court: counts only, never the content of a request or a
 * case file, so the court administrator can see the load without seeing confidential data.
 *
 * @param registered requests the clerk registered
 * @param ruled requests the clerk ruled
 * @param admissible of the ruled ones, those ruled admissible
 * @param inadmissible of the ruled ones, those ruled inadmissible
 * @param pending requests the clerk registered that are still waiting to be ruled
 */
public record ClerkWorkload(String clerkName, boolean active, int registered, int ruled, int admissible,
                            int inadmissible, int pending) {

    public String getClerkName() {
        return clerkName;
    }

    public boolean isActive() {
        return active;
    }

    public int getRegistered() {
        return registered;
    }

    public int getRuled() {
        return ruled;
    }

    public int getAdmissible() {
        return admissible;
    }

    public int getInadmissible() {
        return inadmissible;
    }

    public int getPending() {
        return pending;
    }
}
