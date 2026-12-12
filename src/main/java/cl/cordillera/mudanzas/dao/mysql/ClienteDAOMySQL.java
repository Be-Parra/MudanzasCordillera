package cl.cordillera.mudanzas.dao.mysql;

import cl.cordillera.mudanzas.conexion.ConexionBD;
import cl.cordillera.mudanzas.dao.ClienteDAO;
import cl.cordillera.mudanzas.excepcion.PersistenciaException;
import cl.cordillera.mudanzas.modelo.Cliente;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.util.ArrayList;
import java.util.List;

/**
 * Implementación CONCRETA del DAO de Cliente con JDBC + MySQL.
 * Todas las sentencias usan PreparedStatement con marcadores "?"
 * (nunca se concatenan valores: evita inyección SQL).
 */
public class ClienteDAOMySQL extends BaseDAOMySQL implements ClienteDAO {

    private static final String SQL_INSERTAR =
            "INSERT INTO cliente (rut, nombre_completo, telefono) VALUES (?, ?, ?)";
    private static final String SQL_ACTUALIZAR =
            "UPDATE cliente SET nombre_completo = ?, telefono = ? WHERE rut = ?";
    private static final String SQL_ELIMINAR =
            "DELETE FROM cliente WHERE rut = ?";
    private static final String SQL_BUSCAR =
            "SELECT rut, nombre_completo, telefono FROM cliente WHERE rut = ?";
    private static final String SQL_LISTAR =
            "SELECT rut, nombre_completo, telefono FROM cliente ORDER BY nombre_completo";

    @Override
    public void insertar(Cliente cliente) throws PersistenciaException {
        // try-with-resources: Connection y PreparedStatement se cierran solos
        try (Connection con = ConexionBD.obtenerConexion();
             PreparedStatement ps = con.prepareStatement(SQL_INSERTAR)) {
            ps.setString(1, cliente.getRut());
            ps.setString(2, cliente.getNombreCompleto());
            ps.setString(3, cliente.getTelefono());
            verificarFilasAfectadas(ps.executeUpdate(), "No se pudo registrar el cliente.");
        } catch (SQLIntegrityConstraintViolationException e) {
            // Excepción específica: clave primaria duplicada
            throw new PersistenciaException("Ya existe un cliente con el RUT " + cliente.getRut() + ".", e);
        } catch (SQLException e) {
            throw new PersistenciaException("Error al registrar el cliente: " + e.getMessage(), e);
        }
    }

    @Override
    public void actualizar(Cliente cliente) throws PersistenciaException {
        try (Connection con = ConexionBD.obtenerConexion();
             PreparedStatement ps = con.prepareStatement(SQL_ACTUALIZAR)) {
            ps.setString(1, cliente.getNombreCompleto());
            ps.setString(2, cliente.getTelefono());
            ps.setString(3, cliente.getRut());
            verificarFilasAfectadas(ps.executeUpdate(), "El cliente " + cliente.getRut() + " no existe.");
        } catch (SQLException e) {
            throw new PersistenciaException("Error al actualizar el cliente: " + e.getMessage(), e);
        }
    }

    @Override
    public void eliminar(String rut) throws PersistenciaException {
        try (Connection con = ConexionBD.obtenerConexion();
             PreparedStatement ps = con.prepareStatement(SQL_ELIMINAR)) {
            ps.setString(1, rut);
            verificarFilasAfectadas(ps.executeUpdate(), "El cliente " + rut + " no existe.");
        } catch (SQLIntegrityConstraintViolationException e) {
            // La FK (ON DELETE RESTRICT) impide borrar un cliente con servicios
            throw new PersistenciaException("No se puede eliminar: el cliente tiene servicios asociados.", e);
        } catch (SQLException e) {
            throw new PersistenciaException("Error al eliminar el cliente: " + e.getMessage(), e);
        }
    }

    @Override
    public Cliente buscarPorId(String rut) throws PersistenciaException {
        try (Connection con = ConexionBD.obtenerConexion();
             PreparedStatement ps = con.prepareStatement(SQL_BUSCAR)) {
            ps.setString(1, rut);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapear(rs);
                }
                return null; // no existe
            }
        } catch (SQLException e) {
            throw new PersistenciaException("Error al buscar el cliente: " + e.getMessage(), e);
        }
    }

    @Override
    public List<Cliente> listarTodos() throws PersistenciaException {
        List<Cliente> clientes = new ArrayList<>();
        try (Connection con = ConexionBD.obtenerConexion();
             PreparedStatement ps = con.prepareStatement(SQL_LISTAR);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                clientes.add(mapear(rs)); // cada fila se convierte en un objeto
            }
            return clientes;
        } catch (SQLException e) {
            throw new PersistenciaException("Error al listar clientes: " + e.getMessage(), e);
        }
    }

    /** Mapeo fila -> objeto del modelo. */
    private Cliente mapear(ResultSet rs) throws SQLException {
        return new Cliente(
                rs.getString("rut"),
                rs.getString("nombre_completo"),
                rs.getString("telefono"));
    }
}
