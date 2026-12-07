package mx.edu.utez.judicial.audiencias.filter;

import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.annotation.WebFilter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import mx.edu.utez.judicial.common.api.ApiJson;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@WebFilter("/api/*")
public class ApiKeyFilter implements Filter {

    /** Request attribute with the name of the calling system, as its key says ("" when the key has no name). */
    public static final String API_CLIENT = "apiClient";

    private final ApiCredentials credentials;

    public ApiKeyFilter() {
        this(new ApiCredentials());
    }

    ApiKeyFilter(ApiCredentials credentials) {
        this.credentials = credentials;
    }

    @Override
    public void doFilter(ServletRequest req, ServletResponse res, FilterChain chain)
        throws IOException, ServletException {
        HttpServletRequest request = (HttpServletRequest) req;
        HttpServletResponse response = (HttpServletResponse) res;

        String path = request.getRequestURI().substring(request.getContextPath().length());
        // Health checks (the platform, the other teams) call without a key
        if ("/api/v1/health".equals(path)) {
            chain.doFilter(req, res);
            return;
        }

        String apiKey = request.getHeader("X-Api-Key");
        if (!credentials.isValid(apiKey)) {
            Map<String, Object> errorDetail = new LinkedHashMap<>();
            errorDetail.put("code", "UNAUTHORIZED");
            errorDetail.put("message", "Missing or invalid X-Api-Key header.");
            errorDetail.put("details", List.of());

            Map<String, Object> body = new LinkedHashMap<>();
            body.put("error", errorDetail);

            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            response.setContentType("application/json");
            response.setCharacterEncoding("UTF-8");
            response.getWriter().write(ApiJson.write(body));
            return;
        }

        request.setAttribute(API_CLIENT, credentials.systemFor(apiKey).orElse(""));
        chain.doFilter(req, res);
    }
}
