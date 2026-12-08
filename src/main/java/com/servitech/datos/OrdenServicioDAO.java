package com.servitech.datos;

import com.servitech.modelo.Cliente;
import com.servitech.modelo.OrdenServicio;
import java.sql.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/** Acceso a datos para la tabla orden_servicio. */
public class OrdenServicioDAO {

    private Connection abrirConexion() throws SQLException {
        Connection con = ConexionBD.obtenerConexion();
        try {
            synchronized (OrdenServicioDAO.class) {
                try (ResultSet columnas = con.getMetaData().getColumns(con.getCatalog(), null, "orden_servicio", "cuota_revision")) {
                    if (!columnas.next()) {
                        try (Statement sentencia = con.createStatement()) {
                            try {
                                sentencia.executeUpdate("ALTER TABLE orden_servicio ADD COLUMN cuota_revision DECIMAL(10,2) NOT NULL DEFAULT 150.00");
                            } catch (SQLException ex) {
                                if (ex.getErrorCode() != 1060) throw ex;
                            }
                        }
                    }
                }
            }
            return con;
        } catch (SQLException | RuntimeException ex) {
            con.close();
            throw ex;
        }
    }

    public String consultarProximoFolio() throws SQLException {
        try (Connection con = ConexionBD.obtenerConexion()) {
            return formatearFolio(ConexionBD.consultarProximoId(con,
                    "SHOW TABLE STATUS WHERE Name = 'orden_servicio'"));
        }
    }

    private static String formatearFolio(long id) {
        return String.format(java.util.Locale.ROOT, "OS-%04d", id);
    }

    /** Crea una nueva orden y le genera un folio tipo OS-0001 a partir del id autogenerado (RQF05, RQF06, RQF07). */
    public void insertar(OrdenServicio o) throws SQLException {
        String sql = "INSERT INTO orden_servicio (id_cliente, tipo_equipo, marca_modelo, falla_reportada, "
                + "condiciones_iniciales, fecha_ingreso, estado, costo_mano_obra, costo_total, cuota_revision) VALUES (?,?,?,?,?,?,?,?,?,?)";
        try (Connection con = abrirConexion()) {
            con.setAutoCommit(false);
            try {
                int id;
                try (PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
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
                        if (!rs.next()) throw new SQLException("No se genero el identificador de la orden.");
                        id = rs.getInt(1);
                    }
                }
                String folio = formatearFolio(id);
                try (PreparedStatement ps = con.prepareStatement("UPDATE orden_servicio SET folio=? WHERE id_orden=?")) {
                    ps.setString(1, folio);
                    ps.setInt(2, id);
                    ps.executeUpdate();
                }
                try (PreparedStatement ps = con.prepareStatement(
                        "INSERT INTO historial_estado_orden (id_orden, estado, fecha_cambio) VALUES (?,?,?)")) {
                    ps.setInt(1, id);
                    ps.setString(2, o.getEstado());
                    ps.setTimestamp(3, Timestamp.valueOf(o.getFechaIngreso()));
                    ps.executeUpdate();
                }
                con.commit();
                o.setIdOrden(id);
                o.setFolio(folio);
            } catch (SQLException | RuntimeException ex) {
                con.rollback();
                throw ex;
            }
        }
    }

    public void actualizarEstado(OrdenServicio o) throws SQLException {
        String sql = "UPDATE orden_servicio SET estado=? WHERE id_orden=?";
        try (Connection con = abrirConexion();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, o.getEstado());
            ps.setInt(2, o.getIdOrden());
            ps.executeUpdate();
        }
    }

    public double cambiarEstadoConHistorial(int idOrden, String estadoEsperado, String estado, LocalDateTime fecha) throws SQLException {
        return cambiarEstadoConHistorial(idOrden, estadoEsperado, estado, fecha, null);
    }

    public double cambiarEstadoConHistorial(int idOrden, String estadoEsperado, String estado, LocalDateTime fecha, Double costo) throws SQLException {
        try (Connection con = ConexionBD.obtenerConexion()) {
            con.setAutoCommit(false);
            try {
                boolean registrarCuota = costo != null && "Rechazado".equalsIgnoreCase(estado);
                String sql = costo == null ? "UPDATE orden_servicio SET costo_total=CASE WHEN estado='Rechazado' THEN costo_mano_obra + COALESCE((SELECT SUM(precio_subtotal) FROM detalle_orden WHERE id_orden=?),0) ELSE costo_total END, estado=? WHERE id_orden=? AND estado=? AND estado <> 'Entregado'"
                        : registrarCuota ? "UPDATE orden_servicio SET estado=?, costo_total=?, cuota_revision=? WHERE id_orden=? AND estado=? AND estado <> 'Entregado'"
                        : "UPDATE orden_servicio SET estado=?, costo_total=? WHERE id_orden=? AND estado=? AND estado <> 'Entregado'";
                try (PreparedStatement ps = con.prepareStatement(sql)) {
                    if (costo == null) {
                        ps.setInt(1, idOrden);
                        ps.setString(2, estado);
                    } else {
                        ps.setString(1, estado);
                        ps.setDouble(2, costo);
                        if (registrarCuota) ps.setDouble(3, costo);
                    }
                    int indiceOrden = registrarCuota ? 4 : 3;
                    ps.setInt(indiceOrden, idOrden);
                    ps.setString(indiceOrden + 1, estadoEsperado);
                    if (ps.executeUpdate() == 0) throw new IllegalStateException("El estado de la orden cambio o ya esta cerrada. Busca el folio nuevamente.");
                }
                try (PreparedStatement ps = con.prepareStatement(
                        "INSERT INTO historial_estado_orden (id_orden, estado, fecha_cambio) VALUES (?,?,?)")) {
                    ps.setInt(1, idOrden);
                    ps.setString(2, estado);
                    ps.setTimestamp(3, Timestamp.valueOf(fecha));
                    ps.executeUpdate();
                }
                double costoGuardado;
                try (PreparedStatement ps = con.prepareStatement("SELECT costo_total FROM orden_servicio WHERE id_orden=?")) {
                    ps.setInt(1, idOrden);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) throw new SQLException("No se encontro la orden.");
                        costoGuardado = rs.getDouble(1);
                    }
                }
                con.commit();
                return costoGuardado;
            } catch (SQLException | RuntimeException ex) {
                con.rollback();
                throw ex;
            }
        }
    }

    public double deshacerEstado(int idOrden, int idUltimo, int idAnterior, String estadoAnterior) throws SQLException {
        try (Connection con = ConexionBD.obtenerConexion()) {
            con.setAutoCommit(false);
            try {
                try (PreparedStatement ps = con.prepareStatement("SELECT estado FROM orden_servicio WHERE id_orden=? FOR UPDATE")) {
                    ps.setInt(1, idOrden);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) throw new SQLException("No se encontro la orden.");
                        if ("Entregado".equals(rs.getString(1))) throw new IllegalStateException("No se puede deshacer el estado de una orden entregada.");
                    }
                }
                try (PreparedStatement ps = con.prepareStatement("SELECT id_historial FROM historial_estado_orden WHERE id_orden=? ORDER BY fecha_cambio DESC, id_historial DESC LIMIT 2")) {
                    ps.setInt(1, idOrden);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next() || rs.getInt(1) != idUltimo || !rs.next() || rs.getInt(1) != idAnterior) {
                            throw new IllegalStateException("El historial cambio. Consulta la orden nuevamente.");
                        }
                    }
                }
                try (PreparedStatement ps = con.prepareStatement("DELETE FROM historial_estado_orden WHERE id_historial=? AND id_orden=?")) {
                    ps.setInt(1, idUltimo);
                    ps.setInt(2, idOrden);
                    ps.executeUpdate();
                }
                try (PreparedStatement ps = con.prepareStatement("UPDATE orden_servicio SET costo_total=CASE WHEN estado='Rechazado' THEN costo_mano_obra + COALESCE((SELECT SUM(precio_subtotal) FROM detalle_orden WHERE id_orden=?),0) ELSE costo_total END, estado=? WHERE id_orden=?")) {
                    ps.setInt(1, idOrden);
                    ps.setString(2, estadoAnterior);
                    ps.setInt(3, idOrden);
                    ps.executeUpdate();
                }
                double costo;
                try (PreparedStatement ps = con.prepareStatement("SELECT costo_total FROM orden_servicio WHERE id_orden=?")) {
                    ps.setInt(1, idOrden);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) throw new SQLException("No se encontro la orden.");
                        costo = rs.getDouble(1);
                    }
                }
                con.commit();
                return costo;
            } catch (SQLException | RuntimeException ex) {
                con.rollback();
                throw ex;
            }
        }
    }

    public void actualizarCostoTotal(OrdenServicio o) throws SQLException {
        String sql = "UPDATE orden_servicio SET costo_total=? WHERE id_orden=?";
        try (Connection con = ConexionBD.obtenerConexion();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setDouble(1, o.getCostoTotal());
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

    public void guardarDiagnosticoConHistorial(OrdenServicio o, LocalDateTime fecha, String estadoEsperado) throws SQLException {
        String sql = "UPDATE orden_servicio SET diagnostico_tecnico=?, costo_mano_obra=?, id_tecnico=?, costo_total=?, estado=? WHERE id_orden=? AND estado=? AND estado NOT IN ('Entregado','Rechazado')";
        try (Connection con = ConexionBD.obtenerConexion()) {
            con.setAutoCommit(false);
            try {
                try (PreparedStatement ps = con.prepareStatement(sql)) {
                    ps.setString(1, o.getDiagnosticoTecnico());
                    ps.setDouble(2, o.getCostoManoObra());
                    if (o.getIdTecnico() != null) ps.setInt(3, o.getIdTecnico()); else ps.setNull(3, Types.INTEGER);
                    ps.setDouble(4, o.getCostoTotal());
                    ps.setString(5, o.getEstado());
                    ps.setInt(6, o.getIdOrden());
                    ps.setString(7, estadoEsperado);
                    if (ps.executeUpdate() == 0) throw new IllegalStateException("El estado de la orden cambio o ya esta cerrada. Busca el folio nuevamente.");
                }
                try (PreparedStatement ps = con.prepareStatement("INSERT INTO historial_estado_orden (id_orden, estado, fecha_cambio) VALUES (?,?,?)")) {
                    ps.setInt(1, o.getIdOrden());
                    ps.setString(2, o.getEstado());
                    ps.setTimestamp(3, Timestamp.valueOf(fecha));
                    ps.executeUpdate();
                }
                con.commit();
            } catch (SQLException | RuntimeException ex) {
                con.rollback();
                throw ex;
            }
        }
    }

    /** Cierra la orden al momento del cobro y entrega (RQF11, RQF12). */
    public void registrarCobroYEntrega(OrdenServicio o, String estadoEsperado) throws SQLException {
        String sql = "UPDATE orden_servicio SET costo_total=?, metodo_pago=?, estado=?, fecha_entrega=? WHERE id_orden=? AND estado <> 'Entregado'";
        try (Connection con = ConexionBD.obtenerConexion()) {
            con.setAutoCommit(false);
            try {
                try (PreparedStatement ps = con.prepareStatement("SELECT estado, costo_mano_obra, costo_total FROM orden_servicio WHERE id_orden=? FOR UPDATE")) {
                    ps.setInt(1, o.getIdOrden());
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next() || "Entregado".equalsIgnoreCase(rs.getString("estado"))) throw new IllegalStateException("La orden ya fue entregada o no existe.");
                        String estadoActual = rs.getString("estado");
                        if (!estadoActual.equalsIgnoreCase(estadoEsperado)) throw new IllegalStateException("El estado de la orden cambio. Busca el folio nuevamente.");
                        double totalActual = rs.getDouble("costo_total");
                        if (!"Rechazado".equalsIgnoreCase(estadoActual)) {
                            totalActual = rs.getDouble("costo_mano_obra");
                            try (PreparedStatement detalles = con.prepareStatement("SELECT COALESCE(SUM(precio_subtotal),0) FROM detalle_orden WHERE id_orden=?")) {
                                detalles.setInt(1, o.getIdOrden());
                                try (ResultSet suma = detalles.executeQuery()) {
                                    if (suma.next()) totalActual += suma.getDouble(1);
                                }
                            }
                        }
                        if (Math.abs(totalActual - o.getCostoTotal()) > 0.004) throw new IllegalStateException("El total de la orden cambio. Busca el folio nuevamente.");
                    }
                }
                try (PreparedStatement ps = con.prepareStatement(sql)) {
                    ps.setDouble(1, o.getCostoTotal());
                    ps.setString(2, o.getMetodoPago());
                    ps.setString(3, o.getEstado());
                    ps.setTimestamp(4, Timestamp.valueOf(o.getFechaEntrega()));
                    ps.setInt(5, o.getIdOrden());
                    if (ps.executeUpdate() == 0) throw new IllegalStateException("La orden ya fue entregada o no existe.");
                }
                try (PreparedStatement ps = con.prepareStatement("INSERT INTO historial_estado_orden (id_orden, estado, fecha_cambio) VALUES (?,?,?)")) {
                    ps.setInt(1, o.getIdOrden());
                    ps.setString(2, o.getEstado());
                    ps.setTimestamp(3, Timestamp.valueOf(o.getFechaEntrega()));
                    ps.executeUpdate();
                }
                con.commit();
            } catch (SQLException | RuntimeException ex) {
                con.rollback();
                throw ex;
            }
        }
    }

    public OrdenServicio buscarPorFolio(String folio) throws SQLException {
        String sql = "SELECT o.*, c.nombre_completo, c.telefono, c.correo, c.fecha_registro "
                + "FROM orden_servicio o JOIN cliente c ON o.id_cliente = c.id_cliente WHERE o.folio=?";
        try (Connection con = abrirConexion();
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
        try (Connection con = abrirConexion();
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
                + "WHERE o.estado NOT IN ('Listo','Entregado','Rechazado') ORDER BY o.fecha_ingreso ASC, o.id_orden ASC";
        try (Connection con = abrirConexion();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) lista.add(mapear(rs));
        }
        return lista;
    }

    public List<OrdenServicio> listarRecientes(int limite) throws SQLException {
        return listarPorFecha(limite);
    }

    public List<OrdenServicio> listarTodas() throws SQLException {
        return listarPorFecha(null);
    }

    private List<OrdenServicio> listarPorFecha(Integer limite) throws SQLException {
        List<OrdenServicio> lista = new ArrayList<>();
        String sql = "SELECT o.*, c.nombre_completo, c.telefono, c.correo, c.fecha_registro "
                + "FROM orden_servicio o JOIN cliente c ON o.id_cliente = c.id_cliente "
                + "WHERE o.folio IS NOT NULL ORDER BY o.fecha_ingreso DESC, o.id_orden DESC"
                + (limite == null ? "" : " LIMIT ?");
        try (Connection con = abrirConexion();
             PreparedStatement ps = con.prepareStatement(sql)) {
            if (limite != null) ps.setInt(1, limite);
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
        LocalDate hoy = LocalDate.now();
        Timestamp inicioDia = Timestamp.valueOf(hoy.atStartOfDay());
        Timestamp finDia = Timestamp.valueOf(hoy.plusDays(1).atStartOfDay());
        String sql = "SELECT COALESCE(SUM(o.costo_total), 0) FROM orden_servicio o "
                + "WHERE (o.estado = 'Entregado' AND o.fecha_entrega >= ? AND o.fecha_entrega < ?) "
                + "OR (o.estado = 'Rechazado' AND EXISTS ("
                + "  SELECT 1 FROM historial_estado_orden h "
                + "  WHERE h.id_orden = o.id_orden AND h.estado = 'Rechazado' "
                + "  AND h.fecha_cambio >= ? AND h.fecha_cambio < ?"
                + "))";
        try (Connection con = ConexionBD.obtenerConexion();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setTimestamp(1, inicioDia);
            ps.setTimestamp(2, finDia);
            ps.setTimestamp(3, inicioDia);
            ps.setTimestamp(4, finDia);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getDouble(1);
            }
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