package cl.cordillera.mudanzas.util;

import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Locale;

/**
 * Formato de montos en pesos chilenos: 148000 -> "$148.000".
 */
public final class FormatoUtil {

    private static final DecimalFormat FORMATO_PESOS =
            new DecimalFormat("$#,##0", DecimalFormatSymbols.getInstance(Locale.forLanguageTag("es-CL")));

    private FormatoUtil() {
    }

    public static String pesos(int monto) {
        return FORMATO_PESOS.format(monto);
    }
}
