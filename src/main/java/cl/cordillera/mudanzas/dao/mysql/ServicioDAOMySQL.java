package cl.cordillera.mudanzas.dao.mysql;

import cl.cordillera.mudanzas.conexion.ConexionBD;
import cl.cordillera.mudanzas.dao.ServicioDAO;
import cl.cordillera.mudanzas.excepcion.PersistenciaException;
import cl.cordillera.mudanzas.modelo.Cliente;
import cl.cordillera.mudanzas.modelo.EstadoServicio;
import cl.cordillera.mudanzas.modelo.Flete;
import cl.cordillera.mudanzas.modelo.Mudanza;
import cl.cordillera.mudanzas.modelo.Servicio;
import cl.cordillera.mudanzas.modelo.TipoCarga;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.util.ArrayList;
import java.util.List;

/**
 * Implementación CONCRETA del DAO de Servicio con JDBC + MySQL.
 * La herencia se guarda en BD como "tabla por subclase":
 * servicio (datos comunes) + mudanza / flete (datos propios), unidas por el código.
 */
public class ServicioDAOMySQL extends BaseDAOMySQL implements ServicioDAO {

    // Un solo SELECT trae el servicio con su cliente y su detalle (LEFT JOIN: solo una de las dos existe)
    private static final String SQL_SELECT_BASE =
            "SELECT s.codigo, s.distancia_km, s.id_estado, "
            + "c.rut, c.nombre_completo, c.telefono, "
            + "m.cantidad_ambientes, m.incluye_embalaje, m.con_seguro AS seguro_mudanza, "
            + "f.peso_kg, f.id_tipo_carga, f.con_seguro AS seguro_flete "
            + "FROM servicio s "
            + "JOIN cliente c ON c.rut = s.rut_cliente "
            + "LEFT JOIN mudanza m ON m.codigo = s.codigo "
            + "LEFT JOIN flete f ON f.codigo = s.codigo ";
    private static final String SQL_LISTAR = SQL_SELECT_BASE + "ORDER BY s.codigo";
    private static final String SQL_BUSCAR = SQL_SELECT_BASE + "WHERE s.codigo = ?";

    private static final String SQL_INSERTAR_SERVICIO =
            "INSERT INTO servicio (codigo, rut_cliente, distancia_km, id_estado) VALUES (?, ?, ?, ?)";
    private static final String SQL_INSERTAR_MUDANZA =
            "INSERT INTO mudanza (codigo, cantidad_ambientes, incluye_embalaje, con_seguro) VALUES (?, ?, ?, ?)";
    private static final String SQL_INSERTAR_FLETE =
            "INSERT INTO flete (codigo, peso_kg, id_tipo_carga, con_seguro) VALUES (?, ?, ?, ?)";

    private static final String SQL_ACTUALIZAR_SERVICIO =
            "UPDATE servicio SET rut_cliente = ?, distancia_km = ? WHERE codigo = ?";
    private static final String SQL_ACTUALIZAR_MUDANZA =
            "UPDATE mudanza SET cantidad_ambientes = ?, incluye_embalaje = ?, con_seguro = ? WHERE codigo = ?";
    private static final String SQL_ACTUALIZAR_FLETE =
            "UPDATE flete SET peso_kg = ?, id_tipo_carga = ?, con_seguro = ? WHERE codigo = ?";

    private static final String SQL_ACTUALIZAR_ESTADO =
            "UPDATE servicio SET id_estado = ? WHERE codigo = ?";
    // El detalle (mudanza/flete) se borra solo por ON DELETE CASCADE
    private static final String SQL_ELIMINAR =
            "DELETE FROM servicio WHERE codigo = ?";

    /**
     * Inserta en DOS tablas dentro de una TRANSACCIÓN: o se guardan ambas filas o ninguna.
     */
    @Override
    public void insertar(Servicio servicio) throws PersistenciaException {
        Connection con = null;
        try {
            con = ConexionBD.obtenerConexion();
            con.setAutoCommit(false); // inicio de la transacción

            try (PreparedStatement ps = con.prepareStatement(SQL_INSERTAR_SERVICIO)) {
                ps.setString(1, servicio.getCodigo());
                ps.setString(2, servicio.getCliente().getRut());
                ps.setInt(3, servicio.getDistanciaKm());
                ps.setInt(4, servicio.getEstado().getId());
                verificarFilasAfectadas(ps.executeUpdate(), "No se pudo registrar el servicio.");
            }
            insertarDetalle(con, servicio);

            con.commit(); // confirma ambas inserciones
        } catch (SQLIntegrityConstraintViolationException e) {
            deshacer(con);
            throw new PersistenciaException("Ya existe un servicio con el código " + servicio.getCodigo() + ".", e);
        } catch (SQLException e) {
            deshacer(con);
            throw new PersistenciaException("Error al registrar el servicio: " + e.getMessage(), e);
        } catch (PersistenciaException e) {
            deshacer(con);
            throw e;
        } finally {
            ConexionBD.cerrar(con); // finally: se cierra siempre, haya error o no
        }
    }

    /** Inserta la fila de la tabla hija según el tipo real del objeto. */
    private void insertarDetalle(Connection con, Servicio servicio) throws SQLException, PersistenciaException {
        if (servicio instanceof Mudanza) {
            Mudanza m = (Mudanza) servicio;
            try (PreparedStatement ps = con.prepareStatement(SQL_INSERTAR_MUDANZA)) {
                ps.setString(1, m.getCodigo());
                ps.setInt(2, m.getCantidadAmbientes());
                ps.setBoolean(3, m.isIncluyeEmbalaje());
                ps.setBoolean(4, m.isConSeguro());
                verificarFilasAfectadas(ps.executeUpdate(), "No se pudo registrar el detalle de la mudanza.");
            }
        } else if (servicio instanceof Flete) {
            Flete f = (Flete) servicio;
            try (PreparedStatement ps = con.prepareStatement(SQL_INSERTAR_FLETE)) {
                ps.setString(1, f.getCodigo());
                ps.setInt(2, f.getPesoKg());
                ps.setInt(3, f.getTipoCarga().getId());
                ps.setBoolean(4, f.isConSeguro());
                verificarFilasAfectadas(ps.executeUpdate(), "No se pudo registrar el detalle del flete.");
            }
        }
    }

    /** Actualiza tabla padre e hija en una transacción. El código y el estado no se modifican aquí. */
    @Override
    public void actualizar(Servicio servicio) throws PersistenciaException {
        Connection con = null;
        try {
            con = ConexionBD.obtenerConexion();
            con.setAutoCommit(false);

            try (PreparedStatement ps = con.prepareStatement(SQL_ACTUALIZAR_SERVICIO)) {
                ps.setString(1, servicio.getCliente().getRut());
                ps.setInt(2, servicio.getDistanciaKm());
                ps.setString(3, servicio.getCodigo());
                verificarFilasAfectadas(ps.executeUpdate(), "El servicio " + servicio.getCodigo() + " no existe.");
            }
            actualizarDetalle(con, servicio);

            con.commit();
        } catch (SQLException e) {
            deshacer(con);
            throw new PersistenciaException("Error al actualizar el servicio: " + e.getMessage(), e);
        } catch (PersistenciaException e) {
            deshacer(con);
            throw e;
        } finally {
            ConexionBD.cerrar(con);
        }
    }

    private void actualizarDetalle(Connection con, Servicio servicio) throws SQLException, PersistenciaException {
        if (servicio instanceof Mudanza) {
            Mudanza m = (Mudanza) servicio;
            try (PreparedStatement ps = con.prepareStatement(SQL_ACTUALIZAR_MUDANZA)) {
                ps.setInt(1, m.getCantidadAmbientes());
                ps.setBoolean(2, m.isIncluyeEmbalaje());
                ps.setBoolean(3, m.isConSeguro());
                ps.setString(4, m.getCodigo());
                verificarFilasAfectadas(ps.executeUpdate(), "No se encontró el detalle de la mudanza.");
            }
        } else if (servicio instanceof Flete) {
            Flete f = (Flete) servicio;
            try (PreparedStatement ps = con.prepareStatement(SQL_ACTUALIZAR_FLETE)) {
                ps.setInt(1, f.getPesoKg());
                ps.setInt(2, f.getTipoCarga().getId());
                ps.setBoolean(3, f.isConSeguro());
                ps.setString(4, f.getCodigo());
                verificarFilasAfectadas(ps.executeUpdate(), "No se encontró el detalle del flete.");
            }
        }
    }

    @Override
    public void actualizarEstado(String codigo, EstadoServicio nuevoEstado) throws PersistenciaException {
        try (Connection con = ConexionBD.obtenerConexion();
             PreparedStatement ps = con.prepareStatement(SQL_ACTUALIZAR_ESTADO)) {
            ps.setInt(1, nuevoEstado.getId());
            ps.setString(2, codigo);
            verificarFilasAfectadas(ps.executeUpdate(), "El servicio " + codigo + " no existe.");
        } catch (SQLException e) {
            throw new PersistenciaException("Error al cambiar el estado: " + e.getMessage(), e);
        }
    }

    @Override
    public void eliminar(String codigo) throws PersistenciaException {
        try (Connection con = ConexionBD.obtenerConexion();
             PreparedStatement ps = con.prepareStatement(SQL_ELIMINAR)) {
            ps.setString(1, codigo);
            verificarFilasAfectadas(ps.executeUpdate(), "El servicio " + codigo + " no existe.");
        } catch (SQLException e) {
            throw new PersistenciaException("Error al eliminar el servicio: " + e.getMessage(), e);
        }
    }

    @Override
    public Servicio buscarPorId(String codigo) throws PersistenciaException {
        try (Connection con = ConexionBD.obtenerConexion();
             PreparedStatement ps = con.prepareStatement(SQL_BUSCAR)) {
            ps.setString(1, codigo);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapear(rs);
                }
                return null; // no existe
            }
        } catch (SQLException e) {
            throw new PersistenciaException("Error al buscar el servicio: " + e.getMessage(), e);
        }
    }

    @Override
    public List<Servicio> listarTodos() throws PersistenciaException {
        List<Servicio> servicios = new ArrayList<>();
        try (Connection con = ConexionBD.obtenerConexion();
             PreparedStatement ps = con.prepareStatement(SQL_LISTAR);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                servicios.add(mapear(rs));
            }
            return servicios;
        } catch (SQLException e) {
            throw new PersistenciaException("Error al listar servicios: " + e.getMessage(), e);
        }
    }

    /**
     * Mapeo fila -> objeto. Si la fila trae datos de la tabla mudanza se crea
     * una Mudanza; si no, un Flete. Ambos se devuelven como Servicio (polimorfismo).
     */
    private Servicio mapear(ResultSet rs) throws SQLException {
        Cliente cliente = new Cliente(
                rs.getString("rut"),
                rs.getString("nombre_completo"),
                rs.getString("telefono"));
        String codigo = rs.getString("codigo");
        int distancia = rs.getInt("distancia_km");
        EstadoServicio estado = EstadoServicio.desdeId(rs.getInt("id_estado"));

        int ambientes = rs.getInt("cantidad_ambientes");
        if (!rs.wasNull()) { // existe fila en la tabla mudanza
            return new Mudanza(codigo, cliente, distancia, estado,
                    ambientes, rs.getBoolean("incluye_embalaje"), rs.getBoolean("seguro_mudanza"));
        }
        return new Flete(codigo, cliente, distancia, estado,
                rs.getInt("peso_kg"), TipoCarga.desdeId(rs.getInt("id_tipo_carga")),
                rs.getBoolean("seguro_flete"));
    }
}
