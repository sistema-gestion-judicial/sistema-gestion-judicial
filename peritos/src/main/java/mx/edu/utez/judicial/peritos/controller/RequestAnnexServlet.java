package mx.edu.utez.judicial.peritos.controller;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import mx.edu.utez.judicial.peritos.exception.NotFoundException;
import mx.edu.utez.judicial.peritos.model.RequestAnnex;
import mx.edu.utez.judicial.peritos.service.ExpertRequestService;

@WebServlet("/requests/annex")
public class RequestAnnexServlet extends HttpServlet {

    private final ExpertRequestService requestService = new ExpertRequestService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
        RequestAnnex annex;
        try {
            annex = requestService.annex(request.getParameter("folio"), Long.parseLong(request.getParameter("id")));
        } catch (NotFoundException | NumberFormatException e) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND);
            return;
        }
        Path file = Path.of(annex.getStoredPath());
        if (!Files.isRegularFile(file)) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND);
            return;
        }
        String name = URLEncoder.encode(annex.getFileName(), StandardCharsets.UTF_8).replace("+", "%20");
        response.setContentType("application/pdf");
        response.setHeader("Content-Disposition", "inline; filename*=UTF-8''" + name);
        response.setContentLengthLong(Files.size(file));
        Files.copy(file, response.getOutputStream());
    }
}
