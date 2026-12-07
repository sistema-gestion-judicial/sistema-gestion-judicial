package mx.edu.utez.judicial.oficialia.filter;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import mx.edu.utez.judicial.oficialia.model.UserRole;

/**
 * Decides which paths can be reached without signing in and which ones each role can open.
 * Each role only does its own work: the judicial body administrator keeps the catalogs and registers the
 * administrators, the court administrator manages the users of its court, and only the Oficial de Partes
 * handles demand requests and case files. Paths must already be resolved by the server, with no ".." segments.
 */
final class RouteRules {

    // The password recovery pages are for people who cannot sign in
    private static final Set<String> PUBLIC_PATHS = Set.of("/login", "/password-recovery",
        "/password-recovery/code", "/password-recovery/reset", "/api/v1/health");
    // The system API skips the session check because ApiKeyFilter guards /api/v1/* with X-Api-Key
    private static final List<String> PUBLIC_FOLDERS = List.of("/assets/", "/webjars/", "/api/v1/");
    private static final String PASSWORD_CHANGE_PATH = "/password/change";
    // Demand requests and case files are confidential: only the Oficial de Partes works with them (RF 3, DFR 3.6, 3.7)
    private static final String REQUESTS_PATH = "/demand-requests";
    private static final String CASE_FILES_PATH = "/case-files";
    // The users of a court are managed only by its administrator (RF 1.4), who also sees their workload (counts only)
    private static final Set<String> COURT_ADMIN_PATHS =
        Set.of("/users", "/users/new", "/users/edit", "/users/status", "/workload");
    // The catalogs and the system administrators are managed only by the judicial body administrator (DFR 2.1, 2.9)
    private static final Set<String> CATALOG_PATHS =
        Set.of("/judicial-districts", "/judicial-districts/new", "/judicial-districts/edit",
            "/judicial-districts/status", "/courts/new", "/courts/status",
            "/subject-matters", "/subject-matters/new", "/subject-matters/edit", "/subject-matters/status",
            "/system-admins");
    // Every profile looks up the courts catalog (DFR 2.10)
    private static final String COURTS_PATH = "/courts";
    // "/" and "/index.jsp" only redirect to the home page
    private static final Set<String> JUDICIAL_BODY_ADMIN_PATHS = Stream.concat(
        Stream.of("/home", "/logout", "/", "/index.jsp", PASSWORD_CHANGE_PATH, COURTS_PATH), CATALOG_PATHS.stream())
        .collect(Collectors.toSet());

    private RouteRules() {
    }

    /** While the password is temporary, the only pages open are the one that replaces it and sign out. */
    static boolean isOpenWithTemporaryPassword(String path) {
        return path.equals(PASSWORD_CHANGE_PATH) || path.equals("/logout");
    }

    static boolean isPublic(String path) {
        return PUBLIC_PATHS.contains(path) || PUBLIC_FOLDERS.stream().anyMatch(path::startsWith);
    }

    /**
     * The judicial body administrator only reaches its own pages. For the other roles, paths without a rule
     * here are open.
     */
    static boolean canAccess(String path, UserRole role) {
        if (role == UserRole.JUDICIAL_BODY_ADMIN) {
            return JUDICIAL_BODY_ADMIN_PATHS.contains(path);
        }
        if (isUnder(path, REQUESTS_PATH) || isUnder(path, CASE_FILES_PATH)) {
            return role == UserRole.CLERK;
        }
        if (COURT_ADMIN_PATHS.contains(path)) {
            return role == UserRole.COURT_ADMIN;
        }
        if (CATALOG_PATHS.contains(path)) {
            return false;
        }
        return true;
    }

    private static boolean isUnder(String path, String folder) {
        return path.equals(folder) || path.startsWith(folder + "/");
    }
}
