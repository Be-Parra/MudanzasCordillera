package cl.cordillera.mudanzas.modelo;

/**
 * Subclase de Servicio (HERENCIA) que implementa Asegurable.
 */
public class Flete extends Servicio implements Asegurable {

    public static final String PREFIJO = "FLE";
    public static final int MAX_ACTIVOS = 10;          // regla R3
    public static final int PESO_MIN = 1;
    public static final int PESO_MAX = 3_000;

    // Regla de cálculo (C2)
    public static final int COSTO_BASE = 25_000;
    public static final int COSTO_POR_KG = 20;
    public static final int COSTO_POR_KM = 300;

    private int pesoKg;
    private TipoCarga tipoCarga;
    private boolean conSeguro;

    /** Flete nuevo (estado Solicitado). */
    public Flete(String codigo, Cliente cliente, int distanciaKm,
                 int pesoKg, TipoCarga tipoCarga, boolean conSeguro) {
        super(codigo, cliente, distanciaKm);
        setPesoKg(pesoKg);
        setTipoCarga(tipoCarga);
        this.conSeguro = conSeguro;
    }

    /** Sobrecarga: flete leído desde la BD con su estado. */
    public Flete(String codigo, Cliente cliente, int distanciaKm, EstadoServicio estado,
                 int pesoKg, TipoCarga tipoCarga, boolean conSeguro) {
        super(codigo, cliente, distanciaKm, estado);
        setPesoKg(pesoKg);
        setTipoCarga(tipoCarga);
        this.conSeguro = conSeguro;
    }

    /**
     * POLIMORFISMO: cálculo distinto al de Mudanza.
     * $25.000 + $20 x kg + $300 x km, luego recargo por tipo de carga, luego seguro.
     * Ej: 800 kg, 15 km, Frágil, con seguro = 45.500 x 1,20 + 10.000 = $64.600
     */
    @Override
    public int calcularCosto() {
        int costo = COSTO_BASE
                + pesoKg * COSTO_POR_KG
                + getDistanciaKm() * COSTO_POR_KM;
        costo = tipoCarga.aplicarRecargo(costo); // el recargo NO se aplica al seguro
        return costo + costoSeguro();
    }

    @Override
    public String getTipo() {
        return "Flete";
    }

    @Override
    public String getPrefijo() {
        return PREFIJO;
    }

    @Override
    public String getDetalle() {
        return pesoKg + " kg, carga " + tipoCarga.getNombre();
    }

    @Override
    public int getMaximoActivos() {
        return MAX_ACTIVOS;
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

    public int getPesoKg() {
        return pesoKg;
    }

    public void setPesoKg(int pesoKg) {
        if (pesoKg < PESO_MIN || pesoKg > PESO_MAX) {
            throw new IllegalArgumentException("Peso fuera de rango");
        }
        this.pesoKg = pesoKg;
    }

    public TipoCarga getTipoCarga() {
        return tipoCarga;
    }

    public void setTipoCarga(TipoCarga tipoCarga) {
        if (tipoCarga == null) {
            throw new IllegalArgumentException("El tipo de carga es obligatorio");
        }
        this.tipoCarga = tipoCarga;
    }
}
