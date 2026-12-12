package cl.cordillera.mudanzas.modelo;

/**
 * Comportamiento común (C3): un servicio que puede contratar seguro.
 * Es una INTERFAZ (no un atributo en Servicio) para que un tipo futuro
 * que no admita seguro no esté obligado a implementarlo.
 */
public interface Asegurable {

    /** Valor fijo del seguro en pesos (constante: implícitamente public static final). */
    int VALOR_SEGURO = 10_000;

    boolean isConSeguro();

    void setConSeguro(boolean conSeguro);

    /** Método default: lo heredan Mudanza y Flete sin repetir código. */
    default int costoSeguro() {
        return isConSeguro() ? VALOR_SEGURO : 0;
    }
}
