package com.servitech.datos;

import com.servitech.modelo.Refaccion;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/** Acceso a datos (CRUD) para la tabla refaccion (inventario). */
public class RefaccionDAO {

    public String consultarProximoCodigo() throws SQLException {
        try (Connection con = ConexionBD.obtenerConexion()) {
            long numero = ConexionBD.consultarProximoId(con, "SHOW TABLE STATUS LIKE 'refaccion'");
            try (PreparedStatement buscar = con.prepareStatement("SELECT 1 FROM refaccion WHERE codigo=?")) {
                for (;; numero++) {
                    String codigo = formatearCodigo(numero);
                    buscar.setString(1, codigo);
                    try (ResultSet coincidencia = buscar.executeQuery()) {
                        if (!coincidencia.next()) return codigo;
                    }
                }
            }
        }
    }

    private static String formatearCodigo(long numero) {
        return String.format(java.util.Locale.ROOT, "R-%03d", numero);
    }

    public void insertar(Refaccion r) throws SQLException {
        try (Connection con = ConexionBD.obtenerConexion()) {
            r.setIdRefaccion(insertar(con, r, r.getCodigo()));
        }
    }

    public void insertarConCodigoAutomatico(Refaccion r) throws SQLException {
        try (Connection con = ConexionBD.obtenerConexion()) {
            con.setAutoCommit(false);
            try {
                int id = insertar(con, r, null);
                String codigo = asignarCodigo(con, id);
                con.commit();
                r.setIdRefaccion(id);
                r.setCodigo(codigo);
            } catch (SQLException ex) {
                con.rollback();
                throw ex;
            }
        }
    }

    private String asignarCodigo(Connection con, int id) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement("UPDATE refaccion SET codigo=? WHERE id_refaccion=?")) {
            ps.setInt(2, id);
            for (long numero = id; ; numero++) {
                String codigo = formatearCodigo(numero);
                ps.setString(1, codigo);
                try {
                    ps.executeUpdate();
                    return codigo;
                } catch (SQLIntegrityConstraintViolationException ex) {
                    // Un código de una refacción anterior puede ocupar este número.
                    if (ex.getErrorCode() != 1062) throw ex;
                }
            }
        }
    }

    private int insertar(Connection con, Refaccion r, String codigo) throws SQLException {
        String sql = "INSERT INTO refaccion (codigo, nombre, precio_venta, stock_actual, stock_minimo) VALUES (?,?,?,?,?)";
        try (PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, codigo);
            ps.setString(2, r.getNombre());
            ps.setDouble(3, r.getPrecioVenta());
            ps.setInt(4, r.getStockActual());
            ps.setInt(5, r.getStockMinimo());
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) return rs.getInt(1);
                throw new SQLException("No se generó el identificador de la refacción.");
            }
        }
    }

    public void actualizar(Refaccion r) throws SQLException {
        String sql = "UPDATE refaccion SET nombre=?, precio_venta=?, stock_actual=?, stock_minimo=? WHERE id_refaccion=?";
        try (Connection con = ConexionBD.obtenerConexion();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, r.getNombre());
            ps.setDouble(2, r.getPrecioVenta());
            ps.setInt(3, r.getStockActual());
            ps.setInt(4, r.getStockMinimo());
            ps.setInt(5, r.getIdRefaccion());
            if (ps.executeUpdate() == 0) throw new SQLException("No se encontro la refaccion para actualizar.");
        }
    }

    public void actualizarStock(int idRefaccion, int nuevoStock) throws SQLException {
        String sql = "UPDATE refaccion SET stock_actual=? WHERE id_refaccion=?";
        try (Connection con = ConexionBD.obtenerConexion();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, nuevoStock);
            ps.setInt(2, idRefaccion);
            if (ps.executeUpdate() == 0) throw new SQLException("No se encontro la refaccion para actualizar el stock.");
        }
    }

    public void eliminar(int idRefaccion) throws SQLException {
        String sql = "DELETE FROM refaccion WHERE id_refaccion=?";
        try (Connection con = ConexionBD.obtenerConexion();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, idRefaccion);
            if (ps.executeUpdate() == 0) throw new SQLException("No se encontro la refaccion para eliminar.");
        }
    }

    public Refaccion buscarPorId(int idRefaccion) throws SQLException {
        String sql = "SELECT * FROM refaccion WHERE id_refaccion=?";
        try (Connection con = ConexionBD.obtenerConexion();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, idRefaccion);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return mapear(rs);
            }
        }
        return null;
    }

    public List<Refaccion> listarTodos() throws SQLException {
        List<Refaccion> lista = new ArrayList<>();
        String sql = "SELECT * FROM refaccion ORDER BY nombre";
        try (Connection con = ConexionBD.obtenerConexion();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) lista.add(mapear(rs));
        }
        return lista;
    }

    /** Refacciones cuyo stock ya llego al minimo (para alertas, RQF20). */
    public List<Refaccion> listarBajoMinimo() throws SQLException {
        List<Refaccion> lista = new ArrayList<>();
        String sql = "SELECT * FROM refaccion WHERE stock_actual <= stock_minimo ORDER BY nombre";
        try (Connection con = ConexionBD.obtenerConexion();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) lista.add(mapear(rs));
        }
        return lista;
    }

    private Refaccion mapear(ResultSet rs) throws SQLException {
        return new Refaccion(
                rs.getInt("id_refaccion"),
                rs.getString("codigo"),
                rs.getString("nombre"),
                rs.getDouble("precio_venta"),
                rs.getInt("stock_actual"),
                rs.getInt("stock_minimo")
        );
    }
}
