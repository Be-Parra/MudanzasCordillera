package cl.cordillera.mudanzas.dao;

import cl.cordillera.mudanzas.modelo.Cliente;

/**
 * Contrato DAO para Cliente (identificador: RUT).
 * Hereda las operaciones CRUD de CrudDAO.
 */
public interface ClienteDAO extends CrudDAO<Cliente, String> {
}
