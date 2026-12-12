package cl.cordillera.mudanzas.modelo;

/**
 * Subclase de Servicio (HERENCIA: "una Mudanza ES UN Servicio")
 * que además implementa la interfaz Asegurable.
 */
public class Mudanza extends Servicio implements Asegurable {

    public static final String PREFIJO = "MUD";
    public static final int MAX_ACTIVAS = 5;          // regla R3
    public static final int AMBIENTES_MIN = 1;
    public static final int AMBIENTES_MAX = 6;

    // Regla de cálculo (C2)
    public static final int COSTO_BASE = 50_000;
    public static final int COSTO_POR_AMBIENTE = 20_000;
    public static final int COSTO_POR_KM = 400;
    public static final int COSTO_EMBALAJE = 30_000;

    private int cantidadAmbientes;
    private boolean incluyeEmbalaje;
    private boolean conSeguro;

    /** Mudanza nueva (estado Solicitado). super(...) llama al constructor del padre. */
    public Mudanza(String codigo, Cliente cliente, int distanciaKm,
                   int cantidadAmbientes, boolean incluyeEmbalaje, boolean conSeguro) {
        super(codigo, cliente, distanciaKm);
        setCantidadAmbientes(cantidadAmbientes);
        this.incluyeEmbalaje = incluyeEmbalaje;
        this.conSeguro = conSeguro;
    }

    /** Sobrecarga: mudanza leída desde la BD con su estado. */
    public Mudanza(String codigo, Cliente cliente, int distanciaKm, EstadoServicio estado,
                   int cantidadAmbientes, boolean incluyeEmbalaje, boolean conSeguro) {
        super(codigo, cliente, distanciaKm, estado);
        setCantidadAmbientes(cantidadAmbientes);
        this.incluyeEmbalaje = incluyeEmbalaje;
        this.conSeguro = conSeguro;
    }

    /**
     * POLIMORFISMO: redefine el cálculo del padre.
     * $50.000 + $20.000 x ambiente + $400 x km (+ $30.000 embalaje) (+ seguro).
     * Ej: 3 amb, 20 km, con embalaje, sin seguro = $148.000
     */
    @Override
    public int calcularCosto() {
        int costo = COSTO_BASE
                + cantidadAmbientes * COSTO_POR_AMBIENTE
                + getDistanciaKm() * COSTO_POR_KM;
        if (incluyeEmbalaje) {
            costo += COSTO_EMBALAJE;
        }
        return costo + costoSeguro(); // costoSeguro() viene de la interfaz (método default)
    }

    @Override
    public String getTipo() {
        return "Mudanza";
    }

    @Override
    public String getPrefijo() {
        return PREFIJO;
    }

    @Override
    public String getDetalle() {
        return cantidadAmbientes + " amb., " + (incluyeEmbalaje ? "con embalaje" : "sin embalaje");
    }

    @Override
    public int getMaximoActivos() {
        return MAX_ACTIVAS;
    }

    // ===== Implementación de Asegurable =====

    @Override
    public boolean isConSeguro() {
        return conSeguro;
    }

    @Override
    public void setConSeguro(boolean conSeguro) {
        this.conSeguro = conSeguro;
    }

    // ===== Getters / setters propios =====

    public int getCantidadAmbientes() {
        return cantidadAmbientes;
    }

    public void setCantidadAmbientes(int cantidadAmbientes) {
        if (cantidadAmbientes < AMBIENTES_MIN || cantidadAmbientes > AMBIENTES_MAX) {
            throw new IllegalArgumentException("Cantidad de ambientes fuera de rango");
        }
        this.cantidadAmbientes = cantidadAmbientes;
    }

    public boolean isIncluyeEmbalaje() {
        return incluyeEmbalaje;
    }

    public void setIncluyeEmbalaje(boolean incluyeEmbalaje) {
        this.incluyeEmbalaje = incluyeEmbalaje;
    }
}
