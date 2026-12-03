package mx.edu.utez.judicial.peritos.filter;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import mx.edu.utez.judicial.peritos.model.UserRole;
import org.junit.jupiter.api.Test;

class RouteRulesTest {

    @Test
    void theLoginTheAssetsAndTheApiAreOpen() {
        assertTrue(RouteRules.isPublic("/login"));
        assertTrue(RouteRules.isPublic("/assets/css/peritos.css"));
        assertTrue(RouteRules.isPublic("/api/v1/expert-requests"));
        assertFalse(RouteRules.isPublic("/experts"));
    }

    @Test
    void eachRoleOnlyOpensItsOwnPages() {
        assertTrue(RouteRules.canAccess("/experts", UserRole.ADMIN));
        assertFalse(RouteRules.canAccess("/experts", UserRole.EXPERT));
        assertTrue(RouteRules.canAccess("/my-cases", UserRole.EXPERT));
        assertTrue(RouteRules.canAccess("/my-cases/report", UserRole.EXPERT));
        assertFalse(RouteRules.canAccess("/my-cases", UserRole.ADMIN));
        assertFalse(RouteRules.canAccess("/my-casesx", UserRole.EXPERT));
    }

    @Test
    void bothRolesShareTheHomeAndTheirAccount() {
        assertTrue(RouteRules.canAccess("/home", UserRole.EXPERT));
        assertTrue(RouteRules.canAccess("/password/change", UserRole.ADMIN));
        assertTrue(RouteRules.isOpenWithTemporaryPassword("/logout"));
        assertFalse(RouteRules.isOpenWithTemporaryPassword("/my-cases"));
    }
}
