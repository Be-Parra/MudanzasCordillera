package cl.cordillera.mudanzas.modelo;

/**
 * Estados del servicio en orden (C6). El id coincide con la tabla
 * estado_servicio de la base de datos.
 */
public enum EstadoServicio {
    SOLICITADO(1, "Solicitado"),
    PROGRAMADO(2, "Programado"),
    EN_RUTA(3, "En ruta"),
    COMPLETADO(4, "Completado");

    private final int id;
    private final String nombre;

    EstadoServicio(int id, String nombre) {
        this.id = id;
        this.nombre = nombre;
    }

    public int getId() {
        return id;
    }

    public String getNombre() {
        return nombre;
    }

    /** Devuelve el estado siguiente en el orden, o null si ya es el último. */
    public EstadoServicio siguiente() {
        EstadoServicio[] estados = values();
        int posicion = ordinal() + 1;
        return posicion < estados.length ? estados[posicion] : null;
    }

    /** Convierte el id guardado en la BD al enum (estructura cíclica + condicional). */
    public static EstadoServicio desdeId(int id) {
        for (EstadoServicio estado : values()) {
            if (estado.id == id) {
                return estado;
            }
        }
        throw new IllegalArgumentException("Estado desconocido: " + id);
    }

    @Override
    public String toString() {
        return nombre; // así se muestra en ComboBox y tablas
    }
}
