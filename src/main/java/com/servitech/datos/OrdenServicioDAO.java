package com.servitech.datos;

import com.servitech.modelo.Cliente;
import com.servitech.modelo.OrdenServicio;
import java.sql.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/** Acceso a datos para la tabla orden_servicio. */
public class OrdenServicioDAO {

    /** Crea una nueva orden y le genera un folio tipo OS-0001 a partir del id autogenerado (RQF05, RQF06, RQF07). */
    public void insertar(OrdenServicio o) throws SQLException {
        String sql = "INSERT INTO orden_servicio (id_cliente, tipo_equipo, marca_modelo, falla_reportada, "
                + "condiciones_iniciales, fecha_ingreso, estado, costo_mano_obra, costo_total, cuota_revision) VALUES (?,?,?,?,?,?,?,?,?,?)";
        try (Connection con = ConexionBD.obtenerConexion();
             PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, o.getIdCliente());
            ps.setString(2, o.getTipoEquipo());
            ps.setString(3, o.getMarcaModelo());
            ps.setString(4, o.getFallaReportada());
            ps.setString(5, o.getCondicionesIniciales());
            ps.setTimestamp(6, Timestamp.valueOf(o.getFechaIngreso()));
            ps.setString(7, o.getEstado());
            ps.setDouble(8, o.getCostoManoObra());
            ps.setDouble(9, o.getCostoTotal());
            ps.setDouble(10, o.getCuotaRevision());
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) {
                    o.setIdOrden(rs.getInt(1));
                    o.setFolio(String.format("OS-%04d", o.getIdOrden()));
                }
            }
        }
        actualizarFolio(o);
    }

    private void actualizarFolio(OrdenServicio o) throws SQLException {
        String sql = "UPDATE orden_servicio SET folio=? WHERE id_orden=?";
        try (Connection con = ConexionBD.obtenerConexion();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, o.getFolio());
            ps.setInt(2, o.getIdOrden());
            ps.executeUpdate();
        }
    }

    public void actualizarEstado(OrdenServicio o) throws SQLException {
        String sql = "UPDATE orden_servicio SET estado=? WHERE id_orden=?";
        try (Connection con = ConexionBD.obtenerConexion();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, o.getEstado());
            ps.setInt(2, o.getIdOrden());
            ps.executeUpdate();
        }
    }

    /** Guarda diagnostico tecnico, mano de obra y tecnico asignado (RQF14, RQF15, RQF16). */
    public void actualizarDiagnostico(OrdenServicio o) throws SQLException {
        String sql = "UPDATE orden_servicio SET diagnostico_tecnico=?, costo_mano_obra=?, id_tecnico=? WHERE id_orden=?";
        try (Connection con = ConexionBD.obtenerConexion();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, o.getDiagnosticoTecnico());
            ps.setDouble(2, o.getCostoManoObra());
            if (o.getIdTecnico() != null) ps.setInt(3, o.getIdTecnico()); else ps.setNull(3, Types.INTEGER);
            ps.setInt(4, o.getIdOrden());
            ps.executeUpdate();
        }
    }

    /** Persiste el costo total actual tras recalcular diagnostico o refacciones. */
    public void actualizarCostoTotal(OrdenServicio o) throws SQLException {
        String sql = "UPDATE orden_servicio SET costo_total=? WHERE id_orden=?";
        try (Connection con = ConexionBD.obtenerConexion();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setDouble(1, o.getCostoTotal());
            ps.setInt(2, o.getIdOrden());
            ps.executeUpdate();
        }
    }

    /** Registra el rechazo del presupuesto aplicando la cuota de revision y la fecha de cierre. */
    public void registrarRechazo(OrdenServicio o) throws SQLException {
        String sql = "UPDATE orden_servicio SET cuota_revision=?, costo_total=?, estado=?, fecha_entrega=? WHERE id_orden=?";
        try (Connection con = ConexionBD.obtenerConexion();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setDouble(1, o.getCuotaRevision());
            ps.setDouble(2, o.getCostoTotal());
            ps.setString(3, o.getEstado());
            ps.setTimestamp(4, Timestamp.valueOf(o.getFechaEntrega() != null ? o.getFechaEntrega() : LocalDateTime.now()));
            ps.setInt(5, o.getIdOrden());
            ps.executeUpdate();
        }
    }

    /** Actualiza estado, costo total y limpia entrega/pago cuando se deshace un cierre. */
    public void actualizarTrasDeshacer(OrdenServicio o) throws SQLException {
        String sql = "UPDATE orden_servicio SET estado=?, costo_total=?, fecha_entrega=?, metodo_pago=? WHERE id_orden=?";
        try (Connection con = ConexionBD.obtenerConexion();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, o.getEstado());
            ps.setDouble(2, o.getCostoTotal());
            if (o.getFechaEntrega() != null) {
                ps.setTimestamp(3, Timestamp.valueOf(o.getFechaEntrega()));
            } else {
                ps.setNull(3, Types.TIMESTAMP);
            }
            if (o.getMetodoPago() != null) {
                ps.setString(4, o.getMetodoPago());
            } else {
                ps.setNull(4, Types.VARCHAR);
            }
            ps.setInt(5, o.getIdOrden());
            ps.executeUpdate();
        }
    }

    /** Cierra la orden al momento del cobro y entrega (RQF11, RQF12). */
    public void registrarCobroYEntrega(OrdenServicio o) throws SQLException {
        String sql = "UPDATE orden_servicio SET costo_total=?, metodo_pago=?, estado=?, fecha_entrega=? WHERE id_orden=?";
        try (Connection con = ConexionBD.obtenerConexion();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setDouble(1, o.getCostoTotal());
            ps.setString(2, o.getMetodoPago());
            ps.setString(3, o.getEstado());
            ps.setTimestamp(4, Timestamp.valueOf(o.getFechaEntrega() != null ? o.getFechaEntrega() : LocalDateTime.now()));
            ps.setInt(5, o.getIdOrden());
            ps.executeUpdate();
        }
    }

    public OrdenServicio buscarPorFolio(String folio) throws SQLException {
        String sql = "SELECT o.*, c.nombre_completo, c.telefono, c.correo, c.fecha_registro "
                + "FROM orden_servicio o JOIN cliente c ON o.id_cliente = c.id_cliente WHERE o.folio=?";
        try (Connection con = ConexionBD.obtenerConexion();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, folio);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return mapear(rs);
            }
        }
        return null;
    }

    public OrdenServicio buscarPorId(int idOrden) throws SQLException {
        String sql = "SELECT o.*, c.nombre_completo, c.telefono, c.correo, c.fecha_registro "
                + "FROM orden_servicio o JOIN cliente c ON o.id_cliente = c.id_cliente WHERE o.id_orden=?";
        try (Connection con = ConexionBD.obtenerConexion();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, idOrden);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return mapear(rs);
            }
        }
        return null;
    }

    /** Ordenes aun no terminadas, ordenadas por fecha de ingreso (para alimentar la Cola de pendientes, RQF13). */
    public List<OrdenServicio> listarPendientes() throws SQLException {
        List<OrdenServicio> lista = new ArrayList<>();
        String sql = "SELECT o.*, c.nombre_completo, c.telefono, c.correo, c.fecha_registro "
                + "FROM orden_servicio o JOIN cliente c ON o.id_cliente = c.id_cliente "
                + "WHERE o.estado NOT IN ('Listo','Entregado','Rechazado') ORDER BY o.fecha_ingreso ASC";
        try (Connection con = ConexionBD.obtenerConexion();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) lista.add(mapear(rs));
        }
        return lista;
    }

    public List<OrdenServicio> listarRecientes(int limite) throws SQLException {
        List<OrdenServicio> lista = new ArrayList<>();
        String sql = "SELECT o.*, c.nombre_completo, c.telefono, c.correo, c.fecha_registro "
                + "FROM orden_servicio o JOIN cliente c ON o.id_cliente = c.id_cliente "
                + "ORDER BY o.fecha_ingreso DESC LIMIT ?";
        try (Connection con = ConexionBD.obtenerConexion();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, limite);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) lista.add(mapear(rs));
            }
        }
        return lista;
    }

    public int contarPorEstado(String... estados) throws SQLException {
        StringBuilder placeholders = new StringBuilder();
        for (int i = 0; i < estados.length; i++) placeholders.append(i == 0 ? "?" : ",?");
        String sql = "SELECT COUNT(*) FROM orden_servicio WHERE estado IN (" + placeholders + ")";
        try (Connection con = ConexionBD.obtenerConexion();
             PreparedStatement ps = con.prepareStatement(sql)) {
            for (int i = 0; i < estados.length; i++) ps.setString(i + 1, estados[i]);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getInt(1);
            }
        }
        return 0;
    }

    public double sumarIngresosDelDia() throws SQLException {
        String sql = "SELECT COALESCE(SUM(costo_total),0) FROM orden_servicio "
                + "WHERE estado IN ('Entregado', 'Rechazado') AND DATE(fecha_entrega) = CURDATE()";
        try (Connection con = ConexionBD.obtenerConexion();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) return rs.getDouble(1);
        }
        return 0;
    }

    private OrdenServicio mapear(ResultSet rs) throws SQLException {
        OrdenServicio o = new OrdenServicio();
        o.setIdOrden(rs.getInt("id_orden"));
        o.setFolio(rs.getString("folio"));
        o.setIdCliente(rs.getInt("id_cliente"));
        int idTec = rs.getInt("id_tecnico");
        o.setIdTecnico(rs.wasNull() ? null : idTec);
        o.setTipoEquipo(rs.getString("tipo_equipo"));
        o.setMarcaModelo(rs.getString("marca_modelo"));
        o.setFallaReportada(rs.getString("falla_reportada"));
        o.setCondicionesIniciales(rs.getString("condiciones_iniciales"));
        Timestamp fIngreso = rs.getTimestamp("fecha_ingreso");
        if (fIngreso != null) o.setFechaIngreso(fIngreso.toLocalDateTime());
        o.setEstado(rs.getString("estado"));
        o.setDiagnosticoTecnico(rs.getString("diagnostico_tecnico"));
        o.setCostoManoObra(rs.getDouble("costo_mano_obra"));
        o.setCostoTotal(rs.getDouble("costo_total"));
        o.setCuotaRevision(rs.getDouble("cuota_revision"));
        o.setMetodoPago(rs.getString("metodo_pago"));
        Timestamp fEntrega = rs.getTimestamp("fecha_entrega");
        if (fEntrega != null) o.setFechaEntrega(fEntrega.toLocalDateTime());

        Cliente c = new Cliente();
        c.setIdCliente(o.getIdCliente());
        c.setNombreCompleto(rs.getString("nombre_completo"));
        c.setTelefono(rs.getString("telefono"));
        c.setCorreo(rs.getString("correo"));
        Date fr = rs.getDate("fecha_registro");
        if (fr != null) c.setFechaRegistro(fr.toLocalDate());
        o.setCliente(c);

        return o;
    }
}