package mx.edu.utez.judicial.tocas.domain;

import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Set;

public final class Domain {
    private Domain() {}

    public static final String MAGISTRADO = "MAGISTRADO";
    public static final String ADMIN_TOCAS = "ADMIN_TOCAS";
    public static final String ADMINISTRADOR = "ADMINISTRADOR";
    public static final Set<String> ROLES = Set.of(MAGISTRADO, ADMIN_TOCAS, ADMINISTRADOR);

    public record SessionUser(int id, String email, String fullName, String role) implements Serializable {}
    public record UserRow(int id, String email, String fullName, String role, boolean active, LocalDateTime createdAt) {}
    public record Credentials(UserRow user, String passwordHash, String salt) {}
    public record Sala(int id, String nombre, String ubicacion, String materia, Integer magistradoTitularId,
                       String magistradoTitularNombre, String estado, LocalDate fechaLibre, String distrito) {}
    public record Toca(int id, String folio, String expedienteOrigen, String materia, String juzgadoOrigen,
                       String actor, String demandado, int salaId, String salaNombre, Integer magistradoId,
                       String magistradoNombre, String estado, LocalDate fechaRecepcion, LocalDate fechaConclusion) {}
    public record NewToca(String expedienteOrigen, String materia, String juzgadoOrigen, String actor,
                          String demandado, int salaId, Integer magistradoId, LocalDate fechaRecepcion) {}
    public record TocaDocument(int id, int tocaId, String instancia, String titulo, int paginas, String urlPdf, LocalDate fecha) {}
    public record NewDocument(String instancia, String titulo, int paginas, String urlPdf, LocalDate fecha) {}
    public record Ponencia(int id, int tocaId, int magistradoId, LocalDate fechaPonencia, String anotacion, LocalDateTime createdAt) {}
    public record TocaResolution(int id, int tocaId, String resultando, String considerando, String puntosResolutivos,
                                 String estado, LocalDateTime fechaGuardado) {}
    public record VisualConfig(String logoUrl, String colorPrincipal, String colorSecundario, String colorFondo,
                               String colorNueva, String colorProxima, String colorConcluida) {}
    public record AuditRow(long id, Integer userId, String userEmail, String accion, String entidad, String detalle, LocalDateTime fechaHora) {}
    public record ReportRow(int salaId, String sala, Integer magistradoId, String magistrado, long total,
                            long nuevas, long proximas, long concluidas) {}
}
