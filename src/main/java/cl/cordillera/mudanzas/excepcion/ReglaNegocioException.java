package cl.cordillera.mudanzas.excepcion;

/**
 * Se infringe una regla del negocio: código repetido, más de 3 servicios
 * por cliente (R2), capacidad de mudanzas/fletes activos (R3), etc.
 */
public class ReglaNegocioException extends AppException {

    private static final long serialVersionUID = 1L;

    public ReglaNegocioException(String mensaje) {
        super(mensaje);
    }
}
