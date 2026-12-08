package com.servitech.datos;

import com.servitech.modelo.DetalleOrden;
import com.servitech.modelo.Refaccion;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/** Acceso a datos para la tabla detalle_orden (refacciones asociadas a una orden). */
public class DetalleOrdenDAO {

    /** Inserta el detalle y descuenta automaticamente el stock de la refaccion (RQF17, RQF19). */
    public void insertar(DetalleOrden d) throws SQLException {
        String sql = "INSERT INTO detalle_orden (id_orden, id_refaccion, cantidad, precio_subtotal, mano_de_obra, observaciones) "
                + "VALUES (?,?,?,?,?,?)";
        try (Connection con = ConexionBD.obtenerConexion()) {
            con.setAutoCommit(false);
            try {
                try (PreparedStatement consulta = con.prepareStatement("SELECT estado FROM orden_servicio WHERE id_orden=? FOR UPDATE")) {
                    consulta.setInt(1, d.getIdOrden());
                    try (ResultSet rs = consulta.executeQuery()) {
                        if (!rs.next()) throw new SQLException("No se encontro la orden.");
                        if ("Entregado".equals(rs.getString(1))) throw new IllegalStateException("No se pueden agregar refacciones a una orden entregada.");
                    }
                }
                int stock;
                try (PreparedStatement consulta = con.prepareStatement(
                        "SELECT stock_actual FROM refaccion WHERE id_refaccion=? FOR UPDATE")) {
                    consulta.setInt(1, d.getIdRefaccion());
                    try (ResultSet rs = consulta.executeQuery()) {
                        if (!rs.next()) throw new IllegalStateException("La refaccion ya no existe.");
                        stock = rs.getInt(1);
                    }
                }
                if (d.getCantidad() <= 0 || d.getCantidad() > stock) {
                    throw new IllegalStateException("No hay existencias suficientes de la refaccion.");
                }
                try (PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                    ps.setInt(1, d.getIdOrden());
                    ps.setInt(2, d.getIdRefaccion());
                    ps.setInt(3, d.getCantidad());
                    ps.setDouble(4, d.getPrecioSubtotal());
                    ps.setDouble(5, d.getManoDeObra());
                    ps.setString(6, d.getObservaciones());
                    ps.executeUpdate();
                    try (ResultSet rs = ps.getGeneratedKeys()) {
                        if (rs.next()) d.setIdDetalle(rs.getInt(1));
                    }
                }
                try (PreparedStatement actualizar = con.prepareStatement(
                        "UPDATE refaccion SET stock_actual=? WHERE id_refaccion=?")) {
                    actualizar.setInt(1, stock - d.getCantidad());
                    actualizar.setInt(2, d.getIdRefaccion());
                    actualizar.executeUpdate();
                }
                con.commit();
                if (d.getRefaccion() != null) d.getRefaccion().setStockActual(stock - d.getCantidad());
            } catch (SQLException | RuntimeException ex) {
                con.rollback();
                throw ex;
            }
        }
    }

    public void eliminar(int idDetalle) throws SQLException {
        String sql = "DELETE FROM detalle_orden WHERE id_detalle=?";
        try (Connection con = ConexionBD.obtenerConexion();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, idDetalle);
            ps.executeUpdate();
        }
    }

    public List<DetalleOrden> listarPorOrden(int idOrden) throws SQLException {
        List<DetalleOrden> lista = new ArrayList<>();
        String sql = "SELECT d.*, r.codigo, r.nombre, r.precio_venta, r.stock_actual, r.stock_minimo "
                + "FROM detalle_orden d JOIN refaccion r ON d.id_refaccion = r.id_refaccion WHERE d.id_orden=?";
        try (Connection con = ConexionBD.obtenerConexion();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, idOrden);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) lista.add(mapear(rs));
            }
        }
        return lista;
    }

    private DetalleOrden mapear(ResultSet rs) throws SQLException {
        DetalleOrden d = new DetalleOrden();
        d.setIdDetalle(rs.getInt("id_detalle"));
        d.setIdOrden(rs.getInt("id_orden"));
        d.setIdRefaccion(rs.getInt("id_refaccion"));
        d.setCantidad(rs.getInt("cantidad"));
        d.setPrecioSubtotal(rs.getDouble("precio_subtotal"));
        d.setManoDeObra(rs.getDouble("mano_de_obra"));
        d.setObservaciones(rs.getString("observaciones"));

        Refaccion r = new Refaccion(
                rs.getInt("id_refaccion"),
                rs.getString("codigo"),
                rs.getString("nombre"),
                rs.getDouble("precio_venta"),
                rs.getInt("stock_actual"),
                rs.getInt("stock_minimo")
        );
        d.setRefaccion(r);
        return d;
    }
}
