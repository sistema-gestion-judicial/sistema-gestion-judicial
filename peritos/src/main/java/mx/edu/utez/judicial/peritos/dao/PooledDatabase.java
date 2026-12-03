package mx.edu.utez.judicial.peritos.dao;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.Duration;
import mx.edu.utez.judicial.common.db.Database;
import mx.edu.utez.judicial.common.db.DatabaseConfig;

/**
 * Reuses a few open connections instead of opening a new one for every query, which costs about a second
 * against a remote database. Closing a borrowed connection returns it to the pool.
 */
public class PooledDatabase extends Database implements AutoCloseable {

    /** The shared free database allows 10 connections for the whole team. */
    static final int MAX_CONNECTIONS = 3;

    private final HikariDataSource pool;

    public PooledDatabase(DatabaseConfig config) {
        super(config);
        HikariConfig settings = new HikariConfig();
        settings.setPoolName("peritos");
        settings.setJdbcUrl(config.getUrl());
        settings.setUsername(config.getUser());
        settings.setPassword(config.getPassword());
        settings.setDriverClassName(config.getDriverClass());
        settings.setMaximumPoolSize(MAX_CONNECTIONS);
        settings.setMinimumIdle(1);
        settings.setIdleTimeout(Duration.ofMinutes(5).toMillis());
        settings.setKeepaliveTime(Duration.ofMinutes(2).toMillis());
        settings.setMaxLifetime(Duration.ofMinutes(15).toMillis());
        settings.setConnectionTimeout(Duration.ofSeconds(20).toMillis());
        settings.setInitializationFailTimeout(-1);
        pool = new HikariDataSource(settings);
    }

    @Override
    public Connection getConnection() throws SQLException {
        return pool.getConnection();
    }

    @Override
    public void close() {
        pool.close();
    }
}
