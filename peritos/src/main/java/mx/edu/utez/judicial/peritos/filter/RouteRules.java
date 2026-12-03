package mx.edu.utez.judicial.peritos.filter;

import java.util.List;
import java.util.Set;
import mx.edu.utez.judicial.peritos.model.UserRole;

final class RouteRules {

    static final String PASSWORD_CHANGE_PATH = "/password/change";

    private static final Set<String> PUBLIC_PATHS = Set.of("/login");
    private static final List<String> PUBLIC_FOLDERS = List.of("/assets/", "/webjars/", "/api/v1/");
    private static final Set<String> SHARED_PATHS = Set.of("/", "/home", "/logout", PASSWORD_CHANGE_PATH);
    private static final List<String> EXPERT_FOLDERS = List.of("/my-cases");

    private RouteRules() {
    }

    static boolean isPublic(String path) {
        return PUBLIC_PATHS.contains(path) || PUBLIC_FOLDERS.stream().anyMatch(path::startsWith);
    }

    static boolean isOpenWithTemporaryPassword(String path) {
        return SHARED_PATHS.contains(path);
    }

    static boolean canAccess(String path, UserRole role) {
        if (SHARED_PATHS.contains(path)) {
            return true;
        }
        boolean expertPath = EXPERT_FOLDERS.stream().anyMatch(folder -> path.equals(folder)
            || path.startsWith(folder + "/"));
        return expertPath == (role == UserRole.EXPERT);
    }
}
