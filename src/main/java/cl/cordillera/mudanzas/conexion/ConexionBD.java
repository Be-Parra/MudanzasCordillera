package cl.cordillera.mudanzas.conexion;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/**
 * Clase dedicada a la conexión: centraliza los parámetros (un solo lugar
 * para cambiar usuario/clave) y expone métodos para obtener y cerrar la conexión.
 * Constructor privado: no se instancia, se usa con métodos estáticos.
 */
public final class ConexionBD {

    // Parámetros de configuración (ajustar USUARIO y CLAVE según tu MySQL local)
    private static final String HOST = "localhost";
    private static final String PUERTO = "3306";
    private static final String BASE_DATOS = "mudanzas_cordillera";
    private static final String USUARIO = "root";
    private static final String CLAVE = "";
    private static final String URL = "jdbc:mysql://" + HOST + ":" + PUERTO + "/" + BASE_DATOS
            + "?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=America/Santiago";

    private ConexionBD() {
    }

    /** Abre una conexión nueva. Quien la pide la cierra (try-with-resources o cerrar()). */
    public static Connection obtenerConexion() throws SQLException {
        return DriverManager.getConnection(URL, USUARIO, CLAVE);
    }

    /** Cierra la conexión de forma segura (se usa en el bloque finally de las transacciones). */
    public static void cerrar(Connection conexion) {
        if (conexion != null) {
            try {
                conexion.close();
            } catch (SQLException e) {
                System.err.println("No se pudo cerrar la conexión: " + e.getMessage());
            }
        }
    }

    /** Verifica al iniciar la app que la BD responde (true = conectado). */
    public static boolean probarConexion() {
        try (Connection conexion = obtenerConexion()) {
            return conexion.isValid(2);
        } catch (SQLException e) {
            System.err.println("Sin conexión a la BD: " + e.getMessage());
            return false;
        }
    }
}
