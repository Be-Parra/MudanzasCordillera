package cl.cordillera.mudanzas.repositorio;

import cl.cordillera.mudanzas.dao.ClienteDAO;
import cl.cordillera.mudanzas.excepcion.PersistenciaException;
import cl.cordillera.mudanzas.excepcion.ReglaNegocioException;
import cl.cordillera.mudanzas.modelo.Cliente;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * REPOSITORY de clientes: centraliza las operaciones sobre la colección
 * en memoria y usa el DAO (a través de su INTERFAZ) para persistir.
 * El controlador solo habla con esta clase, nunca con el DAO.
 */
public class ClienteRepository {

    private final ClienteDAO dao;                          // tipo interfaz, no la clase MySQL
    private final List<Cliente> clientes = new ArrayList<>(); // colección tipada

    /** El DAO se INYECTA por constructor (lo crea App). */
    public ClienteRepository(ClienteDAO dao) {
        this.dao = dao;
    }

    /** Carga (o recarga) la colección desde la base de datos. */
    public void cargar() throws PersistenciaException {
        List<Cliente> desdeBD = dao.listarTodos();
        clientes.clear();
        clientes.addAll(desdeBD);
    }

    /** Copia de solo lectura: nadie de afuera puede modificar la lista interna. */
    public List<Cliente> listar() {
        return Collections.unmodifiableList(clientes);
    }

    /** Busca un cliente por RUT. Devuelve null si no existe. */
    public Cliente buscarPorRut(String rut) {
        for (Cliente cliente : clientes) {
            if (cliente.getRut().equalsIgnoreCase(rut)) {
                return cliente;
            }
        }
        return null;
    }

    public void registrar(Cliente cliente) throws ReglaNegocioException, PersistenciaException {
        if (buscarPorRut(cliente.getRut()) != null) {
            throw new ReglaNegocioException("Ya existe un cliente con el RUT " + cliente.getRut() + ".");
        }
        dao.insertar(cliente);   // 1) primero la BD
        clientes.add(cliente);   // 2) si no hubo error, la colección
    }

    public void actualizar(Cliente cliente) throws PersistenciaException {
        dao.actualizar(cliente);
        // Reemplaza el objeto en la colección recorriéndola con índice
        for (int i = 0; i < clientes.size(); i++) {
            if (clientes.get(i).equals(cliente)) {
                clientes.set(i, cliente);
                break;
            }
        }
    }

    public void eliminar(Cliente cliente) throws PersistenciaException {
        dao.eliminar(cliente.getRut()); // si tiene servicios, la FK lo impide y llega PersistenciaException
        clientes.removeIf(c -> c.equals(cliente)); // operación de la API de Collection
    }
}
