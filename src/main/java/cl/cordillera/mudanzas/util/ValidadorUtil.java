package cl.cordillera.mudanzas.util;

import cl.cordillera.mudanzas.excepcion.ValidacionException;

/**
 * Validaciones de los formularios. Si un dato no cumple, lanza
 * ValidacionException con un mensaje que indica QUÉ corregir.
 */
public final class ValidadorUtil {

    public static final String REGEX_RUT = "\\d{7,8}-[\\dkK]";      // 12345678-9 (sin puntos, con guion)
    public static final String REGEX_TELEFONO = "9\\d{8}";          // 9 dígitos, comienza con 9
    public static final String REGEX_CODIGO = "(MUD|FLE)-\\d{4}";   // MUD-0001 / FLE-0042

    private ValidadorUtil() {
    }

    /** Campo de texto obligatorio con largo mínimo. */
    public static String texto(String valor, String campo, int largoMinimo) throws ValidacionException {
        if (valor == null || valor.isBlank()) {
            throw new ValidacionException(campo, "El campo " + campo + " es obligatorio.");
        }
        String limpio = valor.trim();
        if (limpio.length() < largoMinimo) {
            throw new ValidacionException(campo,
                    "El campo " + campo + " debe tener al menos " + largoMinimo + " caracteres.");
        }
        return limpio;
    }

    /** Número entero dentro de un rango. Captura NumberFormatException (excepción específica). */
    public static int entero(String valor, String campo, int min, int max) throws ValidacionException {
        if (valor == null || valor.isBlank()) {
            throw new ValidacionException(campo, "El campo " + campo + " es obligatorio.");
        }
        int numero;
        try {
            numero = Integer.parseInt(valor.trim());
        } catch (NumberFormatException e) {
            throw new ValidacionException(campo,
                    "El campo " + campo + " debe ser un número entero, sin puntos ni letras.");
        }
        if (numero < min || numero > max) {
            throw new ValidacionException(campo,
                    "El campo " + campo + " debe estar entre " + min + " y " + max + ".");
        }
        return numero;
    }

    public static String rut(String valor) throws ValidacionException {
        String rut = texto(valor, "RUT", 1).toUpperCase();
        if (!rut.matches(REGEX_RUT)) {
            throw new ValidacionException("RUT",
                    "El RUT debe ir sin puntos y con guion, por ejemplo 12345678-9.");
        }
        return rut;
    }

    public static String telefono(String valor) throws ValidacionException {
        String telefono = texto(valor, "Teléfono", 1).replace(" ", "");
        if (!telefono.matches(REGEX_TELEFONO)) {
            throw new ValidacionException("Teléfono",
                    "El teléfono debe tener 9 dígitos y comenzar con 9, por ejemplo 912345678.");
        }
        return telefono;
    }

    /** Código con formato PREFIJO-0000 y prefijo acorde al tipo elegido. */
    public static String codigo(String valor, String prefijoEsperado) throws ValidacionException {
        String codigo = texto(valor, "Código", 1).toUpperCase();
        if (!codigo.matches(REGEX_CODIGO)) {
            throw new ValidacionException("Código",
                    "El código debe tener el formato MUD-0001 o FLE-0042 (prefijo, guion y 4 dígitos).");
        }
        if (!codigo.startsWith(prefijoEsperado + "-")) {
            throw new ValidacionException("Código",
                    "El código de este tipo de servicio debe comenzar con " + prefijoEsperado + "-.");
        }
        return codigo;
    }

    /** Valida que se haya elegido una opción en una lista (ComboBox). */
    public static <T> T seleccion(T valor, String campo) throws ValidacionException {
        if (valor == null) {
            throw new ValidacionException(campo, "Debe seleccionar un valor en " + campo + ".");
        }
        return valor;
    }
}
