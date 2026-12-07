package mx.edu.utez.judicial.peritos.controller;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import mx.edu.utez.judicial.peritos.exception.NotFoundException;
import mx.edu.utez.judicial.peritos.model.ExpertDocument;
import mx.edu.utez.judicial.peritos.service.ExpertDocumentService;

/** Opens a PDF of an expert, such as the professional license or the certification. */
@WebServlet("/experts/document")
public class ExpertDocumentServlet extends HttpServlet {

    private final ExpertDocumentService documentService = new ExpertDocumentService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
        try {
            ExpertDocument document = documentService.document(Long.parseLong(request.getParameter("expert")),
                Long.parseLong(request.getParameter("id")));
            PdfFiles.send(response, document.getStoredPath(), document.getFileName());
        } catch (NotFoundException | NumberFormatException e) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND);
        }
    }
}
