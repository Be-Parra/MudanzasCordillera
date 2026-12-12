package cl.cordillera.mudanzas.repositorio;

import cl.cordillera.mudanzas.dao.ServicioDAO;
import cl.cordillera.mudanzas.excepcion.PersistenciaException;
import cl.cordillera.mudanzas.excepcion.ReglaNegocioException;
import cl.cordillera.mudanzas.modelo.Cliente;
import cl.cordillera.mudanzas.modelo.EstadoServicio;
import cl.cordillera.mudanzas.modelo.Servicio;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * REPOSITORY de servicios: mantiene la colección en memoria, aplica las
 * REGLAS DEL NEGOCIO antes de persistir y entrega los datos de los reportes.
 * Trabaja con la interfaz ServicioDAO (no sabe que por debajo hay MySQL).
 */
public class ServicioRepository {

    public static final int MAX_SERVICIOS_POR_CLIENTE = 3; // regla R2

    private final ServicioDAO dao;
    private final List<Servicio> servicios = new ArrayList<>(); // guarda Mudanzas y Fletes juntos

    public ServicioRepository(ServicioDAO dao) {
        this.dao = dao;
    }

    public void cargar() throws PersistenciaException {
        List<Servicio> desdeBD = dao.listarTodos();
        servicios.clear();
        servicios.addAll(desdeBD);
    }

    // ===================== Consultas (SOBRECARGA de listar) =====================

    /** Todos los servicios. */
    public List<Servicio> listar() {
        return Collections.unmodifiableList(servicios);
    }

    /** Sobrecarga: solo los servicios en un estado. */
    public List<Servicio> listar(EstadoServicio estado) {
        List<Servicio> resultado = new ArrayList<>();
        for (Servicio s : servicios) {
            if (s.getEstado() == estado) {
                resultado.add(s);
            }
        }
        return resultado;
    }

    /** Sobrecarga: solo los servicios de un cliente. */
    public List<Servicio> listar(Cliente cliente) {
        List<Servicio> resultado = new ArrayList<>();
        for (Servicio s : servicios) {
            if (s.getCliente().equals(cliente)) {
                resultado.add(s);
            }
        }
        return resultado;
    }

    /** Busca un servicio por código. Devuelve null si no existe. */
    public Servicio buscarPorCodigo(String codigo) {
        for (Servicio s : servicios) {
            if (s.getCodigo().equalsIgnoreCase(codigo)) {
                return s;
            }
        }
        return null;
    }

    /** Cuenta los servicios activos (no Completados) del mismo tipo que el recibido. */
    public int contarActivosDelTipo(Class<? extends Servicio> tipo) {
        int contador = 0;
        for (Servicio s : servicios) {
            if (s.getClass() == tipo && s.estaActivo()) {
                contador++;
            }
        }
        return contador;
    }

    /** Sugiere el siguiente código libre: MUD-0004, FLE-0011, etc. */
    public String generarSiguienteCodigo(String prefijo) {
        int mayor = 0;
        for (Servicio s : servicios) {
            if (s.getCodigo().startsWith(prefijo + "-")) {
                int numero = Integer.parseInt(s.getCodigo().substring(4));
                mayor = Math.max(mayor, numero);
            }
        }
        return String.format("%s-%04d", prefijo, mayor + 1);
    }

    // ===================== Operaciones CRUD con reglas =====================

    public void registrar(Servicio nuevo) throws ReglaNegocioException, PersistenciaException {
        // C5: el código no se repite
        if (buscarPorCodigo(nuevo.getCodigo()) != null) {
            throw new ReglaNegocioException("Ya existe un servicio con el código " + nuevo.getCodigo() + ".");
        }
        // C6: todo servicio se registra en estado Solicitado
        nuevo.setEstado(EstadoServicio.SOLICITADO);
        validarLimiteCliente(nuevo.getCliente(), null);
        // R3: capacidad del tipo (usa getMaximoActivos() polimórfico)
        if (contarActivosDelTipo(nuevo.getClass()) >= nuevo.getMaximoActivos()) {
            throw new ReglaNegocioException("No se pueden registrar más servicios de tipo " + nuevo.getTipo()
                    + ": máximo " + nuevo.getMaximoActivos() + " que no estén Completados.");
        }
        dao.insertar(nuevo);
        servicios.add(nuevo);
    }

    public void actualizar(Servicio editado) throws ReglaNegocioException, PersistenciaException {
        int indice = indiceDe(editado.getCodigo());
        if (indice < 0) {
            throw new ReglaNegocioException("El servicio " + editado.getCodigo() + " no existe.");
        }
        Servicio original = servicios.get(indice);
        if (original.getClass() != editado.getClass()) {
            throw new ReglaNegocioException("No se puede cambiar el tipo de un servicio ya registrado.");
        }
        editado.setEstado(original.getEstado()); // el estado solo cambia con "Avanzar estado"
        if (!original.getCliente().equals(editado.getCliente())) {
            validarLimiteCliente(editado.getCliente(), editado.getCodigo());
        }
        dao.actualizar(editado);
        servicios.set(indice, editado);
    }

    /** Avanza al siguiente estado en orden: Solicitado -> Programado -> En ruta -> Completado. */
    public EstadoServicio avanzarEstado(Servicio servicio) throws ReglaNegocioException, PersistenciaException {
        EstadoServicio siguiente = servicio.getEstado().siguiente();
        if (siguiente == null) {
            throw new ReglaNegocioException("El servicio " + servicio.getCodigo() + " ya está Completado.");
        }
        dao.actualizarEstado(servicio.getCodigo(), siguiente);
        servicio.setEstado(siguiente);
        return siguiente;
    }

    public void eliminar(Servicio servicio) throws PersistenciaException {
        dao.eliminar(servicio.getCodigo());
        servicios.removeIf(s -> s.getCodigo().equals(servicio.getCodigo()));
    }

    /** R2: máximo 3 servicios por cliente (se excluye el propio servicio al editar). */
    private void validarLimiteCliente(Cliente cliente, String codigoExcluido) throws ReglaNegocioException {
        int cantidad = 0;
        for (Servicio s : listar(cliente)) {
            if (!s.getCodigo().equals(codigoExcluido)) {
                cantidad++;
            }
        }
        if (cantidad >= MAX_SERVICIOS_POR_CLIENTE) {
            throw new ReglaNegocioException("El cliente " + cliente.getNombreCompleto()
                    + " ya tiene " + MAX_SERVICIOS_POR_CLIENTE + " servicios (máximo permitido).");
        }
    }

    private int indiceDe(String codigo) {
        for (int i = 0; i < servicios.size(); i++) {
            if (servicios.get(i).getCodigo().equals(codigo)) {
                return i;
            }
        }
        return -1;
    }

    // ===================== Reportes (Map + polimorfismo) =====================

    /** Cantidad de servicios por estado. LinkedHashMap mantiene el orden de inserción. */
    public Map<EstadoServicio, Integer> contarPorEstado() {
        Map<EstadoServicio, Integer> conteo = new LinkedHashMap<>();
        for (EstadoServicio estado : EstadoServicio.values()) {
            conteo.put(estado, 0); // parten todos en 0, en el orden del enum
        }
        for (Servicio s : servicios) {
            conteo.put(s.getEstado(), conteo.get(s.getEstado()) + 1);
        }
        return conteo;
    }

    /** Monto total por tipo. calcularCosto() se resuelve según el tipo real de cada objeto. */
    public Map<String, Integer> totalPorTipo() {
        Map<String, Integer> totales = new LinkedHashMap<>();
        for (Servicio s : servicios) {
            totales.put(s.getTipo(), totales.getOrDefault(s.getTipo(), 0) + s.calcularCosto());
        }
        return totales;
    }

    /** Cantidad de servicios por tipo. */
    public Map<String, Integer> cantidadPorTipo() {
        Map<String, Integer> cantidades = new LinkedHashMap<>();
        for (Servicio s : servicios) {
            cantidades.put(s.getTipo(), cantidades.getOrDefault(s.getTipo(), 0) + 1);
        }
        return cantidades;
    }

    /** Monto total por cliente, ordenado alfabéticamente (TreeMap). */
    public Map<String, Integer> totalPorCliente() {
        Map<String, Integer> totales = new TreeMap<>();
        for (Servicio s : servicios) {
            String clave = s.getCliente().toString();
            totales.put(clave, totales.getOrDefault(clave, 0) + s.calcularCosto());
        }
        return totales;
    }

    public int calcularIngresoTotal() {
        int total = 0;
        for (Servicio s : servicios) {
            total += s.calcularCosto(); // polimorfismo sobre una colección de distintos subtipos
        }
        return total;
    }

    /** Servicio de mayor costo, o null si no hay servicios. */
    public Servicio servicioDeMayorCosto() {
        Servicio mayor = null;
        for (Servicio s : servicios) {
            if (mayor == null || s.calcularCosto() > mayor.calcularCosto()) {
                mayor = s;
            }
        }
        return mayor;
    }
}
