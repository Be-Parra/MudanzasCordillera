package cl.cordillera.mudanzas.excepcion;

/**
 * Dato ingresado por el usuario con formato o rango incorrecto.
 * Guarda el nombre del campo para que la vista pueda marcarlo en rojo.
 */
public class ValidacionException extends AppException {

    private static final long serialVersionUID = 1L;

    private final String campo;

    public ValidacionException(String campo, String mensaje) {
        super(mensaje);
        this.campo = campo;
    }

    public String getCampo() {
        return campo;
    }
}
