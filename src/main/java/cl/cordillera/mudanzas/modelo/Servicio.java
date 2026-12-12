package cl.cordillera.mudanzas.modelo;

/**
 * Elemento principal (C1). Clase ABSTRACTA: no existe un "servicio" genérico,
 * solo Mudanza o Flete. Define los datos comunes y obliga a las hijas a
 * implementar su propio cálculo de costo (polimorfismo).
 */
public abstract class Servicio {

    public static final int DISTANCIA_MIN = 1;
    public static final int DISTANCIA_MAX = 500;

    private final String codigo;       // final: no se puede modificar después de registrado (C5)
    private Cliente cliente;           // colaboración: referencia a otro objeto del modelo
    private int distanciaKm;
    private EstadoServicio estado;

    /** Constructor para un servicio NUEVO: siempre parte en Solicitado (C6). */
    protected Servicio(String codigo, Cliente cliente, int distanciaKm) {
        this(codigo, cliente, distanciaKm, EstadoServicio.SOLICITADO);
    }

    /** Sobrecarga del constructor: usado al leer desde la BD con su estado real. */
    protected Servicio(String codigo, Cliente cliente, int distanciaKm, EstadoServicio estado) {
        if (codigo == null || codigo.isBlank()) {
            throw new IllegalArgumentException("El código es obligatorio");
        }
        this.codigo = codigo;
        setCliente(cliente);
        setDistanciaKm(distanciaKm);
        setEstado(estado);
    }

    // ===== Métodos abstractos: cada subclase los redefine (@Override) =====

    /** Costo del servicio en pesos. Mudanza y Flete lo calculan distinto. */
    public abstract int calcularCosto();

    /** Nombre del tipo ("Mudanza" / "Flete"). */
    public abstract String getTipo();

    /** Prefijo del código ("MUD" / "FLE"). */
    public abstract String getPrefijo();

    /** Resumen de los datos propios del subtipo, para la tabla. */
    public abstract String getDetalle();

    /** Capacidad máxima de servicios activos de este tipo (R3). */
    public abstract int getMaximoActivos();

    // ===== Comportamiento común =====

    /** Un servicio está activo mientras no esté Completado (se usa en la regla R3). */
    public boolean estaActivo() {
        return estado != EstadoServicio.COMPLETADO;
    }

    // ===== Getters y setters (encapsulamiento con validación) =====

    public String getCodigo() {
        return codigo;
    }

    public Cliente getCliente() {
        return cliente;
    }

    public void setCliente(Cliente cliente) {
        if (cliente == null) {
            throw new IllegalArgumentException("El cliente es obligatorio");
        }
        this.cliente = cliente;
    }

    public int getDistanciaKm() {
        return distanciaKm;
    }

    public void setDistanciaKm(int distanciaKm) {
        if (distanciaKm < DISTANCIA_MIN || distanciaKm > DISTANCIA_MAX) {
            throw new IllegalArgumentException("Distancia fuera de rango");
        }
        this.distanciaKm = distanciaKm;
    }

    public EstadoServicio getEstado() {
        return estado;
    }

    public void setEstado(EstadoServicio estado) {
        if (estado == null) {
            throw new IllegalArgumentException("El estado es obligatorio");
        }
        this.estado = estado;
    }

    @Override
    public String toString() {
        return codigo + " - " + getTipo() + " - " + cliente.getNombreCompleto();
    }
}
