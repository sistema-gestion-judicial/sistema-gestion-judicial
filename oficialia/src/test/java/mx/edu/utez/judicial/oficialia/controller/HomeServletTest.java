package mx.edu.utez.judicial.oficialia.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;

import mx.edu.utez.judicial.oficialia.model.UserRole;
import org.junit.jupiter.api.Test;

class HomeServletTest {

    @Test
    void eachRoleStartsOnItsOwnWork() {
        assertEquals("/judicial-districts", HomeServlet.startPage(UserRole.JUDICIAL_BODY_ADMIN));
        assertEquals("/users", HomeServlet.startPage(UserRole.COURT_ADMIN));
        assertEquals("/demand-requests", HomeServlet.startPage(UserRole.CLERK));
    }
}
