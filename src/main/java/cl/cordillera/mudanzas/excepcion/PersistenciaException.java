package cl.cordillera.mudanzas.excepcion;

/**
 * Error al acceder a la base de datos. El DAO envuelve la SQLException
 * original (causa) con un mensaje entendible para el usuario.
 */
public class PersistenciaException extends AppException {

    private static final long serialVersionUID = 1L;

    public PersistenciaException(String mensaje) {
        super(mensaje);
    }

    public PersistenciaException(String mensaje, Throwable causa) {
        super(mensaje, causa);
    }
}
