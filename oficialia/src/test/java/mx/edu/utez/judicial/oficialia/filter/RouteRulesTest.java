package mx.edu.utez.judicial.oficialia.filter;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import mx.edu.utez.judicial.oficialia.model.UserRole;
import org.junit.jupiter.api.Test;

class RouteRulesTest {

    @Test
    void opensTheExactPublicPaths() {
        assertTrue(RouteRules.isPublic("/login"));
        assertTrue(RouteRules.isPublic("/api/v1/health"));
    }

    @Test
    void opensTheStaticFolders() {
        assertTrue(RouteRules.isPublic("/assets/css/oficialia.css"));
        assertTrue(RouteRules.isPublic("/webjars/bootstrap/5.3.3/css/bootstrap.min.css"));
    }

    @Test
    void opensThePasswordRecoveryPagesForPeopleWhoCannotSignIn() {
        assertTrue(RouteRules.isPublic("/password-recovery"));
        assertTrue(RouteRules.isPublic("/password-recovery/code"));
        assertTrue(RouteRules.isPublic("/password-recovery/reset"));
    }

    @Test
    void opensTheSystemApiGuardedByItsKeyFilter() {
        assertTrue(RouteRules.isPublic("/api/v1/courts"));
    }

    @Test
    void keepsApiPathsOutsideTheKeyFilterPrivate() {
        assertFalse(RouteRules.isPublic("/api"));
        assertFalse(RouteRules.isPublic("/api/v2/x"));
    }

    @Test
    void doesNotOpenPathsThatOnlyStartLikeAPublicOne() {
        assertFalse(RouteRules.isPublic("/login-history"));
        assertFalse(RouteRules.isPublic("/login/anything"));
        assertFalse(RouteRules.isPublic("/assets"));
        assertFalse(RouteRules.isPublic("/password-recovery/other"));
        assertFalse(RouteRules.isPublic("/password-recovery-admin"));
    }

    @Test
    void keepsApplicationPagesPrivate() {
        assertFalse(RouteRules.isPublic("/demand-requests"));
        assertFalse(RouteRules.isPublic("/logout"));
    }

    @Test
    void onlyTheClerkRegistersRequests() {
        assertTrue(RouteRules.canAccess("/demand-requests/new", UserRole.CLERK));
        assertFalse(RouteRules.canAccess("/demand-requests/new", UserRole.COURT_ADMIN));
        assertFalse(RouteRules.canAccess("/demand-requests/new", UserRole.JUDICIAL_BODY_ADMIN));
    }

    @Test
    void onlyTheClerkSeesAndRulesRequests() {
        for (String path : new String[] {"/demand-requests", "/demand-requests/detail", "/demand-requests/rule",
            "/demand-requests/receipt"}) {
            assertTrue(RouteRules.canAccess(path, UserRole.CLERK), path);
            assertFalse(RouteRules.canAccess(path, UserRole.COURT_ADMIN), path);
            assertFalse(RouteRules.canAccess(path, UserRole.JUDICIAL_BODY_ADMIN), path);
        }
    }

    @Test
    void theJudicialBodyAdministratorDoesNotSeeRequests() {
        assertFalse(RouteRules.canAccess("/demand-requests", UserRole.JUDICIAL_BODY_ADMIN));
        assertFalse(RouteRules.canAccess("/demand-requests/detail", UserRole.JUDICIAL_BODY_ADMIN));
    }

    @Test
    void everyRoleReachesTheHomePage() {
        for (UserRole role : UserRole.values()) {
            assertTrue(RouteRules.canAccess("/home", role));
        }
    }

    @Test
    void theJudicialBodyAdministratorReachesHomeSignOutAndTheEntryRedirect() {
        assertTrue(RouteRules.canAccess("/logout", UserRole.JUDICIAL_BODY_ADMIN));
        assertTrue(RouteRules.canAccess("/", UserRole.JUDICIAL_BODY_ADMIN));
        assertTrue(RouteRules.canAccess("/index.jsp", UserRole.JUDICIAL_BODY_ADMIN));
    }

    @Test
    void theJudicialBodyAdministratorReachesNothingElse() {
        assertFalse(RouteRules.canAccess("/demand-requests/new", UserRole.JUDICIAL_BODY_ADMIN));
        assertFalse(RouteRules.canAccess("/demand-requests-report", UserRole.JUDICIAL_BODY_ADMIN));
        assertFalse(RouteRules.canAccess("/any-future-page", UserRole.JUDICIAL_BODY_ADMIN));
    }

    @Test
    void onlyTheCourtAdministratorSeesTheWorkload() {
        assertTrue(RouteRules.canAccess("/workload", UserRole.COURT_ADMIN));
        assertFalse(RouteRules.canAccess("/workload", UserRole.CLERK));
        assertFalse(RouteRules.canAccess("/workload", UserRole.JUDICIAL_BODY_ADMIN));
    }

    @Test
    void theJudicialBodyAdministratorRegistersTheSystemAdministrators() {
        assertTrue(RouteRules.canAccess("/system-admins", UserRole.JUDICIAL_BODY_ADMIN));
        assertFalse(RouteRules.canAccess("/system-admins", UserRole.COURT_ADMIN));
        assertFalse(RouteRules.canAccess("/system-admins", UserRole.CLERK));
    }

    @Test
    void otherRolesKeepPathsWithoutARuleOpen() {
        assertTrue(RouteRules.canAccess("/any-future-page", UserRole.COURT_ADMIN));
        assertTrue(RouteRules.canAccess("/demand-requests-report", UserRole.CLERK));
    }

    @Test
    void onlyTheCourtAdministratorManagesUsers() {
        for (String path : new String[] {"/users", "/users/new", "/users/edit", "/users/status"}) {
            assertTrue(RouteRules.canAccess(path, UserRole.COURT_ADMIN), path);
            assertFalse(RouteRules.canAccess(path, UserRole.CLERK), path);
            assertFalse(RouteRules.canAccess(path, UserRole.JUDICIAL_BODY_ADMIN), path);
        }
    }

    @Test
    void everyRoleReachesThePasswordChangePage() {
        for (UserRole role : UserRole.values()) {
            assertTrue(RouteRules.canAccess("/password/change", role), role.name());
        }
    }

    @Test
    void withATemporaryPasswordOnlyThePasswordChangeAndSignOutAreOpen() {
        assertTrue(RouteRules.isOpenWithTemporaryPassword("/password/change"));
        assertTrue(RouteRules.isOpenWithTemporaryPassword("/logout"));
        assertFalse(RouteRules.isOpenWithTemporaryPassword("/home"));
        assertFalse(RouteRules.isOpenWithTemporaryPassword("/demand-requests"));
        assertFalse(RouteRules.isOpenWithTemporaryPassword("/users/new"));
    }

    @Test
    void onlyTheJudicialBodyAdministratorManagesTheCatalogs() {
        for (String path : new String[] {"/judicial-districts", "/judicial-districts/new", "/judicial-districts/edit",
            "/judicial-districts/status", "/courts/status",
            "/subject-matters", "/subject-matters/new", "/subject-matters/edit", "/subject-matters/status"}) {
            assertTrue(RouteRules.canAccess(path, UserRole.JUDICIAL_BODY_ADMIN), path);
            assertFalse(RouteRules.canAccess(path, UserRole.COURT_ADMIN), path);
            assertFalse(RouteRules.canAccess(path, UserRole.CLERK), path);
        }
    }

    @Test
    void onlyTheJudicialBodyAdministratorRegistersCourts() {
        assertTrue(RouteRules.canAccess("/courts/new", UserRole.JUDICIAL_BODY_ADMIN));
        assertFalse(RouteRules.canAccess("/courts/new", UserRole.COURT_ADMIN));
        assertFalse(RouteRules.canAccess("/courts/new", UserRole.CLERK));
    }

    @Test
    void everyRoleLooksUpTheCourtsCatalog() {
        for (UserRole role : UserRole.values()) {
            assertTrue(RouteRules.canAccess("/courts", role), role.name());
        }
    }

    @Test
    void onlyTheClerkCorrectsARequest() {
        assertTrue(RouteRules.canAccess("/demand-requests/edit", UserRole.CLERK));
        assertFalse(RouteRules.canAccess("/demand-requests/edit", UserRole.COURT_ADMIN));
        assertFalse(RouteRules.canAccess("/demand-requests/edit", UserRole.JUDICIAL_BODY_ADMIN));
    }

    @Test
    void onlyTheClerkSeesCaseFilesAndMovesThemToSecondInstance() {
        for (String path : new String[] {"/case-files", "/case-files/detail", "/case-files/receipt"}) {
            assertTrue(RouteRules.canAccess(path, UserRole.CLERK), path);
            assertFalse(RouteRules.canAccess(path, UserRole.COURT_ADMIN), path);
            assertFalse(RouteRules.canAccess(path, UserRole.JUDICIAL_BODY_ADMIN), path);
        }
        assertTrue(RouteRules.canAccess("/case-files/second-instance", UserRole.CLERK));
        assertFalse(RouteRules.canAccess("/case-files/second-instance", UserRole.COURT_ADMIN));
    }
}
