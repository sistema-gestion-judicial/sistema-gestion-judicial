package mx.edu.utez.judicial.tocas.db;

import java.sql.SQLException;

public class DataAccessException extends RuntimeException {
    private final String sqlState;

    public DataAccessException(SQLException cause) {
        super(cause.getMessage(), cause);
        this.sqlState = cause.getSQLState();
    }

    public boolean isConstraintViolation() {
        return sqlState != null && sqlState.startsWith("23");
    }
}
