package com.servitech.datos;

import com.servitech.modelo.HistorialEstado;
import java.sql.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/** Acceso a datos para la tabla historial_estado_orden (base de la Pila de historial). */
public class HistorialEstadoDAO {

    public void insertar(int idOrden, String estado, LocalDateTime fecha) throws SQLException {
        String sql = "INSERT INTO historial_estado_orden (id_orden, estado, fecha_cambio) VALUES (?,?,?)";
        try (Connection con = ConexionBD.obtenerConexion();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, idOrden);
            ps.setString(2, estado);
            ps.setTimestamp(3, Timestamp.valueOf(fecha));
            ps.executeUpdate();
        }
    }

    /** Devuelve el historial en orden cronologico ascendente, listo para apilarse en la Pila. */
    public List<HistorialEstado> listarPorOrden(int idOrden) throws SQLException {
        List<HistorialEstado> lista = new ArrayList<>();
        String sql = "SELECT * FROM historial_estado_orden WHERE id_orden=? ORDER BY fecha_cambio ASC, id_historial ASC";
        try (Connection con = ConexionBD.obtenerConexion();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, idOrden);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    lista.add(new HistorialEstado(
                            rs.getInt("id_historial"),
                            rs.getInt("id_orden"),
                            rs.getString("estado"),
                            rs.getTimestamp("fecha_cambio").toLocalDateTime()
                    ));
                }
            }
        }
        return lista;
    }

    /** Elimina el ultimo cambio registrado (usado por "deshacer" al desapilar). */
    public void eliminarUltimo(int idOrden) throws SQLException {
        String sql = "DELETE FROM historial_estado_orden WHERE id_orden=? ORDER BY fecha_cambio DESC, id_historial DESC LIMIT 1";
        try (Connection con = ConexionBD.obtenerConexion();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, idOrden);
            ps.executeUpdate();
        }
    }
}
