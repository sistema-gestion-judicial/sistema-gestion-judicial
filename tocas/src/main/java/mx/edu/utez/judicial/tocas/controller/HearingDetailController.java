package mx.edu.utez.judicial.tocas.controller;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import mx.edu.utez.judicial.tocas.model.Appeal;
import mx.edu.utez.judicial.tocas.model.Hearing;
import mx.edu.utez.judicial.tocas.model.User;
import mx.edu.utez.judicial.tocas.service.AppealService;
import mx.edu.utez.judicial.tocas.service.BusinessException;
import mx.edu.utez.judicial.tocas.service.HearingService;
import mx.edu.utez.judicial.tocas.service.NotFoundException;

import java.io.IOException;

/** Hearing detail with its record: GET /tocas/hearing?id=, POST /tocas/hearing/entry and /tocas/hearing/finish. */
@jakarta.servlet.annotation.MultipartConfig(maxFileSize = 21L * 1024 * 1024, maxRequestSize = 22L * 1024 * 1024)
@WebServlet("/tocas/hearing/*")
public class HearingDetailController extends BaseController {
    private final HearingService hearingService = new HearingService();
    private final AppealService appealService = new AppealService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        User user = currentUser(request);
        try {
            // GET /tocas/hearing/act?id= : the signed hearing record (PDF), shown inline
            if ("/act".equals(request.getPathInfo())) {
                byte[] pdf = hearingService.signedActBytes(user, intParam(request, "id", 0));
                response.setContentType("application/pdf");
                response.setHeader("Content-Disposition", "inline; filename=\"acta-firmada.pdf\"");
                response.setHeader("X-Content-Type-Options", "nosniff");
                response.setContentLength(pdf.length);
                response.getOutputStream().write(pdf);
                return;
            }
            Hearing hearing = hearingService.getOwned(user, intParam(request, "id", 0));
            Appeal appeal = appealService.getOwned(user, hearing.getAppealId());
            request.setAttribute("hearing", hearing);
            request.setAttribute("appeal", appeal);
            request.setAttribute("entries", hearing.getEntries());
            request.setAttribute("entryTypes", HearingService.ENTRY_TYPES);
            request.setAttribute("attendees", hearingService.attendees(appeal));
            request.setAttribute("location", HearingService.location(hearing.getRoomName()));
            request.setAttribute("durationText", hearingService.durationText(hearing));
            request.setAttribute("signedAct", hearingService.signedAct(hearing, appeal));
            request.setAttribute("minDate", mx.edu.utez.judicial.tocas.service.AppClock.today());
            // GET /tocas/hearing/print?id= : the hearing record on the official sheet, to print, sign and seal
            if ("/print".equals(request.getPathInfo())) {
                request.setAttribute("autoPrint", "1".equals(request.getParameter("auto")));
                render(request, response, "hearings/print");
                return;
            }
            render(request, response, "hearings/detail");
        } catch (NotFoundException e) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND, e.getMessage());
        }
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        User user = currentUser(request);
        int id = intParam(request, "id", 0);
        String action = request.getPathInfo() == null ? "" : request.getPathInfo();
        String back = "/tocas/hearing?id=" + id;
        try {
            switch (action) {
                case "/entry" -> {
                    try {
                        hearingService.addEntry(user, id, stringParam(request, "type"), request.getParameter("text"));
                    } catch (BusinessException e) {
                        flashError(request, e.getMessage());
                    }
                    redirect(request, response, back);
                }
                case "/finish" -> {
                    try {
                        Hearing h = hearingService.finish(user, id);
                        flashSuccess(request, "Ponencia concluida. La toca sigue abierta: ya puede redactar la resolución.");
                    } catch (BusinessException e) {
                        flashError(request, e.getMessage());
                    }
                    redirect(request, response, back);
                }
                case "/reschedule" -> {
                    try {
                        java.time.LocalDate date = java.time.LocalDate.parse(stringParam(request, "date"));
                        java.time.LocalTime time = java.time.LocalTime.parse(stringParam(request, "time"));
                        Hearing h = hearingService.reschedule(user, id, date, time);
                        flashSuccess(request, "Ponencia reprogramada para el " + mx.edu.utez.judicial.tocas.service.FormatUtils.dateNum(h.getDate())
                                + " a las " + mx.edu.utez.judicial.tocas.service.FormatUtils.time12(h.getTime()) + ".");
                    } catch (java.time.format.DateTimeParseException e) {
                        flashError(request, "Seleccione una fecha y hora válidas.");
                    } catch (BusinessException e) {
                        flashError(request, e.getMessage());
                    }
                    redirect(request, response, back);
                }
                case "/upload" -> {
                    try {
                        jakarta.servlet.http.Part part = request.getPart("file");
                        if (part == null || part.getSize() == 0) throw new BusinessException("Seleccione un archivo PDF.");
                        try (java.io.InputStream in = part.getInputStream()) {
                            hearingService.uploadSignedAct(user, id, part.getSubmittedFileName(), in);
                        }
                        flashSuccess(request, "Acta firmada cargada. Ya forma parte del expediente completo.");
                    } catch (BusinessException e) {
                        flashError(request, e.getMessage());
                    } catch (IllegalStateException e) {
                        flashError(request, "El archivo excede el máximo de 20 MB.");
                    }
                    redirect(request, response, back);
                }
                default -> response.sendError(HttpServletResponse.SC_NOT_FOUND);
            }
        } catch (NotFoundException e) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND, e.getMessage());
        }
    }
}
