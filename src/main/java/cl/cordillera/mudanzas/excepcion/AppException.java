package cl.cordillera.mudanzas.excepcion;

/**
 * Excepción base de la aplicación (checked). Las tres excepciones propias
 * heredan de ella, así el controlador puede capturarlas por separado.
 */
public abstract class AppException extends Exception {

    private static final long serialVersionUID = 1L;

    protected AppException(String mensaje) {
        super(mensaje);
    }

    protected AppException(String mensaje, Throwable causa) {
        super(mensaje, causa);
    }
}
