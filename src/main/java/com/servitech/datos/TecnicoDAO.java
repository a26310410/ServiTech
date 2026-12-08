package com.servitech.datos;

import com.servitech.modelo.Tecnico;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/** Acceso a datos (CRUD) para la tabla tecnico. */
public class TecnicoDAO {

    public void insertar(Tecnico t) throws SQLException {
        String sql = "INSERT INTO tecnico (nombre, especialidad, telefono, usuario_app) VALUES (?,?,?,?)";
        try (Connection con = ConexionBD.obtenerConexion();
             PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, t.getNombre());
            ps.setString(2, t.getEspecialidad());
            ps.setString(3, t.getTelefono());
            ps.setString(4, t.getUsuarioApp());
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) t.setIdTecnico(rs.getInt(1));
            }
        }
    }

    public void actualizar(Tecnico t) throws SQLException {
        String sql = "UPDATE tecnico SET nombre=?, especialidad=?, telefono=?, usuario_app=? WHERE id_tecnico=?";
        try (Connection con = ConexionBD.obtenerConexion();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, t.getNombre());
            ps.setString(2, t.getEspecialidad());
            ps.setString(3, t.getTelefono());
            ps.setString(4, t.getUsuarioApp());
            ps.setInt(5, t.getIdTecnico());
            if (ps.executeUpdate() == 0) throw new SQLException("No se encontro el tecnico para actualizar.");
        }
    }

    public void eliminar(int idTecnico) throws SQLException {
        String sql = "DELETE FROM tecnico WHERE id_tecnico=?";
        try (Connection con = ConexionBD.obtenerConexion();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, idTecnico);
            if (ps.executeUpdate() == 0) throw new SQLException("No se encontro el tecnico para eliminar.");
        }
    }

    public List<Tecnico> listarTodos() throws SQLException {
        List<Tecnico> lista = new ArrayList<>();
        String sql = "SELECT * FROM tecnico ORDER BY nombre";
        try (Connection con = ConexionBD.obtenerConexion();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) lista.add(mapear(rs));
        }
        return lista;
    }

    public Tecnico buscarPorId(int idTecnico) throws SQLException {
        String sql = "SELECT * FROM tecnico WHERE id_tecnico=?";
        try (Connection con = ConexionBD.obtenerConexion();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, idTecnico);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return mapear(rs);
            }
        }
        return null;
    }

    private Tecnico mapear(ResultSet rs) throws SQLException {
        return new Tecnico(
                rs.getInt("id_tecnico"),
                rs.getString("nombre"),
                rs.getString("especialidad"),
                rs.getString("telefono"),
                rs.getString("usuario_app")
        );
    }
}
