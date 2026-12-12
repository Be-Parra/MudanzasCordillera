package cl.cordillera.mudanzas.dao.mysql;

import cl.cordillera.mudanzas.excepcion.PersistenciaException;
import java.sql.Connection;
import java.sql.SQLException;

/**
 * Clase base abstracta de los DAO MySQL: reúne el código que comparten
 * (verificar filas afectadas y deshacer transacciones) para no repetirlo.
 */
public abstract class BaseDAOMySQL {

    /** Toda operación de escritura debe afectar exactamente una fila. */
    protected void verificarFilasAfectadas(int filas, String mensajeSiFalla) throws PersistenciaException {
        if (filas != 1) {
            throw new PersistenciaException(mensajeSiFalla);
        }
    }

    /** Deshace la transacción si algo falló a medio camino. */
    protected void deshacer(Connection conexion) {
        if (conexion != null) {
            try {
                conexion.rollback();
            } catch (SQLException e) {
                System.err.println("No se pudo hacer rollback: " + e.getMessage());
            }
        }
    }
}
