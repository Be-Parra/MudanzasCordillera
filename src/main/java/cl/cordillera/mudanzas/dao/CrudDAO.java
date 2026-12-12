package cl.cordillera.mudanzas.dao;

import cl.cordillera.mudanzas.excepcion.PersistenciaException;
import java.util.List;

/**
 * CONTRATO genérico del patrón DAO: define QUÉ operaciones existen,
 * no CÓMO se hacen. T = entidad, K = tipo de su identificador.
 */
public interface CrudDAO<T, K> {

    void insertar(T entidad) throws PersistenciaException;

    void actualizar(T entidad) throws PersistenciaException;

    void eliminar(K id) throws PersistenciaException;

    /** Devuelve la entidad con ese id, o null si no existe. */
    T buscarPorId(K id) throws PersistenciaException;

    List<T> listarTodos() throws PersistenciaException;
}
