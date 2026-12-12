package cl.cordillera.mudanzas.modelo;

/**
 * Tipos de carga de un Flete y su recargo (C2). El id coincide con la
 * tabla tipo_carga de la base de datos.
 */
public enum TipoCarga {
    GENERAL(1, "General", 0),
    FRAGIL(2, "Frágil", 20),
    REFRIGERADA(3, "Refrigerada", 35);

    private final int id;
    private final String nombre;
    private final int recargoPorcentaje;

    TipoCarga(int id, String nombre, int recargoPorcentaje) {
        this.id = id;
        this.nombre = nombre;
        this.recargoPorcentaje = recargoPorcentaje;
    }

    public int getId() {
        return id;
    }

    public String getNombre() {
        return nombre;
    }

    public int getRecargoPorcentaje() {
        return recargoPorcentaje;
    }

    /** Aplica el recargo al costo: Frágil +20 %, Refrigerada +35 %. */
    public int aplicarRecargo(int costo) {
        return costo + (costo * recargoPorcentaje / 100);
    }

    public static TipoCarga desdeId(int id) {
        for (TipoCarga tipo : values()) {
            if (tipo.id == id) {
                return tipo;
            }
        }
        throw new IllegalArgumentException("Tipo de carga desconocido: " + id);
    }

    @Override
    public String toString() {
        return nombre;
    }
}
