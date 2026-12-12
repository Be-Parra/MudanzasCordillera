package cl.cordillera.mudanzas.dao;

import cl.cordillera.mudanzas.excepcion.PersistenciaException;
import cl.cordillera.mudanzas.modelo.EstadoServicio;
import cl.cordillera.mudanzas.modelo.Servicio;

/**
 * Contrato DAO para Servicio (identificador: código). Además del CRUD
 * agrega una operación propia para avanzar el estado.
 */
public interface ServicioDAO extends CrudDAO<Servicio, String> {

    void actualizarEstado(String codigo, EstadoServicio nuevoEstado) throws PersistenciaException;
}
