package mx.edu.utez.judicial.peritos.controller;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.MultipartConfig;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.Part;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import mx.edu.utez.judicial.common.api.ApiJson;
import mx.edu.utez.judicial.peritos.dao.SpecialtyCatalog;
import mx.edu.utez.judicial.peritos.exception.NotFoundException;
import mx.edu.utez.judicial.peritos.model.DocumentKind;
import mx.edu.utez.judicial.peritos.model.ExpertForm;
import mx.edu.utez.judicial.peritos.model.PhoneCountry;
import mx.edu.utez.judicial.peritos.model.Subject;
import mx.edu.utez.judicial.peritos.service.ExpertDocumentService;
import mx.edu.utez.judicial.peritos.service.ExpertService;

@WebServlet({"/experts/new", "/experts/edit"})
@MultipartConfig(maxFileSize = 60L * 1024 * 1024, maxRequestSize = 60L * 1024 * 1024)
public class ExpertFormServlet extends HttpServlet {

    public static final String FLASH_REGISTERED = "expertRegistered";
    public static final String FLASH_UPDATED = "expertUpdated";
    public static final String FLASH_SUCCESS = "flashSuccess";
    public static final String FLASH_TEMPORARY_PASSWORD = "expertTemporaryPassword";

    private static final String VIEW = "/WEB-INF/views/experts/form.jsp";
    private static final String LIST = "/experts";

    private record Upload(String fileName, byte[] data) {
    }

    private final ExpertService expertService = new ExpertService();
    private final ExpertDocumentService documentService = new ExpertDocumentService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        Long id = editedId(request);
        ExpertForm form = new ExpertForm();
        if (id != null) {
            try {
                form = ExpertForm.of(expertService.get(id));
            } catch (NotFoundException e) {
                response.sendError(HttpServletResponse.SC_NOT_FOUND, e.getMessage());
                return;
            }
        }
        Object issued = request.getSession().getAttribute(ExpertPasswordServlet.FLASH_ISSUED_PASSWORD);
        if (issued != null) {
            request.getSession().removeAttribute(ExpertPasswordServlet.FLASH_ISSUED_PASSWORD);
            request.setAttribute(ExpertPasswordServlet.FLASH_ISSUED_PASSWORD, issued);
        }
        show(request, response, id, form, Map.of());
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        Long id = editedId(request);
        ExpertForm form = new ExpertForm();
        form.setFirstName(request.getParameter("firstName"));
        form.setLastName(request.getParameter("lastName"));
        form.setEmail(request.getParameter("email"));
        form.setPhoneCountry(request.getParameter("phoneCountry"));
        form.setPhone(request.getParameter("phone"));
        form.setProfessionalLicense(request.getParameter("professionalLicense"));
        form.setSpecialty(request.getParameter("specialty"));
        String[] subjects = request.getParameterValues("subjects");
        form.setSubjects(subjects == null ? List.of() : Arrays.asList(subjects));
        form.setCertificationExpiry(request.getParameter("certificationExpiry"));

        Map<DocumentKind, Upload> uploads = Map.of();
        String uploadProblem = null;
        try {
            uploads = readUploads(request);
        } catch (IllegalStateException e) {
            uploadProblem = tooLargeMessage(e);
        }
        Map<String, String> errors = new LinkedHashMap<>();
        try {
            errors.putAll(expertService.validate(form, id));
        } catch (NotFoundException e) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND, e.getMessage());
            return;
        }
        if (uploadProblem != null) {
            errors.put("documents", uploadProblem);
        } else {
            errors.putAll(documentErrors(uploads, id == null));
        }
        if (!errors.isEmpty()) {
            show(request, response, id, form, errors);
            return;
        }

        ExpertService.Saving saving;
        try {
            saving = id == null ? expertService.register(form) : expertService.update(id, form);
        } catch (NotFoundException e) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND, e.getMessage());
            return;
        }
        if (!saving.isSaved()) {
            show(request, response, id, form, saving.errors());
            return;
        }
        for (Map.Entry<DocumentKind, Upload> upload : uploads.entrySet()) {
            try (InputStream content = new ByteArrayInputStream(upload.getValue().data())) {
                documentService.upload(saving.expert().getId(), upload.getKey(), upload.getValue().fileName(),
                    content);
            }
        }
        if (id == null) {
            request.getSession().setAttribute(FLASH_REGISTERED, saving.expert().getFullName());
            request.getSession().setAttribute(FLASH_TEMPORARY_PASSWORD, saving.temporaryPassword());
        } else {
            request.getSession().setAttribute(FLASH_SUCCESS,
                "Se guardaron los cambios de " + saving.expert().getFullName() + ".");
        }
        response.sendRedirect(request.getContextPath() + LIST);
    }

    /** One PDF per kind, read from the form field of that kind. */
    private static Map<DocumentKind, Upload> readUploads(HttpServletRequest request)
            throws IOException, ServletException {
        Map<DocumentKind, Upload> uploads = new EnumMap<>(DocumentKind.class);
        for (Part part : request.getParts()) {
            for (DocumentKind kind : DocumentKind.values()) {
                if (kind.getField().equals(part.getName()) && part.getSize() > 0) {
                    try (InputStream content = part.getInputStream()) {
                        uploads.put(kind, new Upload(part.getSubmittedFileName(),
                            content.readNBytes((int) ExpertDocumentService.MAX_BYTES + 1)));
                    }
                }
            }
        }
        return uploads;
    }

    /** Both files are required when registering; when editing a new file only replaces the current one. */
    private Map<String, String> documentErrors(Map<DocumentKind, Upload> uploads, boolean registering) {
        Map<String, String> errors = new LinkedHashMap<>();
        for (DocumentKind kind : DocumentKind.values()) {
            Upload upload = uploads.get(kind);
            if (upload == null) {
                if (registering) {
                    errors.put(kind.getField(), ExpertForm.REQUIRED);
                }
                continue;
            }
            String problem = documentService.problemWith(upload.fileName(), upload.data());
            if (problem != null) {
                errors.put(kind.getField(), problem);
            }
        }
        return errors;
    }

    private static String tooLargeMessage(IllegalStateException e) {
        Throwable cause = e.getCause() == null ? e : e.getCause();
        return cause.getClass().getSimpleName().startsWith("FileSize")
            ? ExpertDocumentService.TOO_LARGE
            : ExpertDocumentService.REQUEST_TOO_LARGE;
    }

    private static Long editedId(HttpServletRequest request) {
        if (!request.getServletPath().endsWith("/edit")) {
            return null;
        }
        try {
            return Long.valueOf(request.getParameter("id"));
        } catch (NumberFormatException e) {
            return -1L;
        }
    }

    private void show(HttpServletRequest request, HttpServletResponse response, Long id, ExpertForm form,
                      Map<String, String> errors) throws ServletException, IOException {
        boolean editing = id != null && id > 0;
        request.setAttribute("expertId", id);
        request.setAttribute("documentKinds", DocumentKind.values());
        request.setAttribute("currentDocuments", editing ? documentService.current(id) : Map.of());
        request.setAttribute("otherDocuments", editing ? documentService.others(id) : List.of());
        request.setAttribute("form", form);
        request.setAttribute("errors", errors);
        request.setAttribute("missingCount", ExpertForm.missingCount(errors));
        request.setAttribute("subjectOptions", Subject.values());
        request.setAttribute("phoneCountries", PhoneCountry.values());
        request.setAttribute("specialtyNames", ApiJson.write(SpecialtyCatalog.getInstance().findAll().stream()
            .flatMap(branch -> branch.getSpecialties().stream())
            .sorted()
            .toList()));
        request.getRequestDispatcher(VIEW).forward(request, response);
    }
}
