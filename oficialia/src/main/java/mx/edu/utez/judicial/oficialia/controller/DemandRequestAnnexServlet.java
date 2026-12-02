package mx.edu.utez.judicial.oficialia.controller;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import mx.edu.utez.judicial.oficialia.exception.AccessDeniedException;
import mx.edu.utez.judicial.oficialia.exception.NotFoundException;
import mx.edu.utez.judicial.oficialia.filter.AuthFilter;
import mx.edu.utez.judicial.oficialia.model.Annex;
import mx.edu.utez.judicial.oficialia.model.User;
import mx.edu.utez.judicial.oficialia.service.AnnexStorage;
import mx.edu.utez.judicial.oficialia.service.DemandRequestService;

/**
 * Opens the PDF of an annex of a demand request (DFR 3.3). Like the detail, only the staff of the request's court
 * can open it. The annex is chosen by its position in the request, so the path on disk never reaches the page.
 */
@WebServlet("/demand-requests/annex")
public class DemandRequestAnnexServlet extends HttpServlet {

    private static final String MISSING = "El archivo de este anexo no está disponible.";

    private final DemandRequestService demandRequestService = new DemandRequestService();
    private final AnnexStorage annexStorage = AnnexStorage.getDefault();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        User user = (User) request.getSession().getAttribute(AuthFilter.SESSION_USER);
        List<Annex> annexes;
        try {
            annexes = demandRequestService.getForCourt(request.getParameter("folio"), user.getCourtName())
                .getAnnexes();
        } catch (NotFoundException e) {
            ErrorView.notFound(request, response, e.getMessage());
            return;
        } catch (AccessDeniedException e) {
            ErrorView.forbidden(request, response, e.getMessage());
            return;
        }
        int position = position(request.getParameter("n"));
        if (position < 1 || position > annexes.size()) {
            ErrorView.notFound(request, response, MISSING);
            return;
        }
        Annex annex = annexes.get(position - 1);
        Optional<Path> file = annexStorage.find(annex.getStoredPath());
        if (file.isEmpty()) {
            ErrorView.notFound(request, response, MISSING);
            return;
        }
        response.setContentType("application/pdf");
        response.setContentLengthLong(Files.size(file.get()));
        // Opens in the browser's viewer with the name the clerk chose, accents included
        response.setHeader("Content-Disposition", "inline; filename*=UTF-8''"
            + URLEncoder.encode(annex.getFileName(), StandardCharsets.UTF_8).replace("+", "%20"));
        response.setHeader("X-Content-Type-Options", "nosniff");
        response.setHeader("Cache-Control", "private, no-store");
        Files.copy(file.get(), response.getOutputStream());
    }

    /** The annex number, counting from 1; 0 when it is missing or not a number. */
    private static int position(String value) {
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException e) {
            return 0;
        }
    }
}
