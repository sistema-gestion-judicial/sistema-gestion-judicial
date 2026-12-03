package mx.edu.utez.judicial.peritos.filter;

import java.util.List;
import java.util.Set;
import mx.edu.utez.judicial.peritos.model.UserRole;

final class RouteRules {

    static final String PASSWORD_CHANGE_PATH = "/password/change";

    private static final Set<String> PUBLIC_PATHS = Set.of("/login", "/api/v1/health");
    private static final List<String> PUBLIC_FOLDERS = List.of("/assets/", "/webjars/");
    private static final Set<String> SHARED_PATHS = Set.of("/", "/home", "/logout", PASSWORD_CHANGE_PATH);

    private RouteRules() {
    }

    static boolean isPublic(String path) {
        return PUBLIC_PATHS.contains(path) || PUBLIC_FOLDERS.stream().anyMatch(path::startsWith);
    }

    static boolean isOpenWithTemporaryPassword(String path) {
        return SHARED_PATHS.contains(path);
    }

    static boolean canAccess(String path, UserRole role) {
        return SHARED_PATHS.contains(path) || role == UserRole.ADMIN;
    }
}
