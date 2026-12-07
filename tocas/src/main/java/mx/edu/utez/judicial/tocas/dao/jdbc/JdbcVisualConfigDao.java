package mx.edu.utez.judicial.tocas.dao.jdbc;

import mx.edu.utez.judicial.common.db.Database;
import mx.edu.utez.judicial.tocas.db.Tx;
import mx.edu.utez.judicial.tocas.domain.Domain.VisualConfig;

public class JdbcVisualConfigDao {
    private final Database db;

    public JdbcVisualConfigDao(Database db) { this.db = db; }

    public VisualConfig get() {
        return Tx.one(db, "SELECT logo_url, color_principal, color_secundario, color_fondo, color_nueva, color_proxima, "
            + "color_concluida FROM visual_config WHERE id = 1", Tx.NONE,
            rs -> new VisualConfig(rs.getString("logo_url"), rs.getString("color_principal"), rs.getString("color_secundario"),
                rs.getString("color_fondo"), rs.getString("color_nueva"), rs.getString("color_proxima"),
                rs.getString("color_concluida")))
            .orElseGet(() -> new VisualConfig(null, "#8A1538", "#B38E5D", "#F5F5F5", "#1E88E5", "#F9A825", "#2E7D32"));
    }

    public void update(VisualConfig v) {
        Tx.update(db, "INSERT INTO visual_config (id, logo_url, color_principal, color_secundario, color_fondo, color_nueva, "
            + "color_proxima, color_concluida) VALUES (1, ?, ?, ?, ?, ?, ?, ?) ON DUPLICATE KEY UPDATE logo_url = VALUES(logo_url), "
            + "color_principal = VALUES(color_principal), color_secundario = VALUES(color_secundario), "
            + "color_fondo = VALUES(color_fondo), color_nueva = VALUES(color_nueva), color_proxima = VALUES(color_proxima), "
            + "color_concluida = VALUES(color_concluida)", ps -> {
                ps.setString(1, v.logoUrl());
                ps.setString(2, v.colorPrincipal());
                ps.setString(3, v.colorSecundario());
                ps.setString(4, v.colorFondo());
                ps.setString(5, v.colorNueva());
                ps.setString(6, v.colorProxima());
                ps.setString(7, v.colorConcluida());
            });
    }
}
