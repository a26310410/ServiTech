package com.servitech.datos;

import com.servitech.modelo.Usuario;
import com.servitech.util.Seguridad;
import java.sql.*;

/** Acceso a datos para la tabla usuario; incluye la logica de autenticacion. */
public class UsuarioDAO {

    /**
     * Valida usuario y contrasena contra la base de datos (RQF04).
     * Devuelve el Usuario autenticado o null si las credenciales son incorrectas.
     */
    public Usuario autenticar(String nombreUsuario, String passwordPlano) throws SQLException {
        String sql = "SELECT * FROM usuario WHERE nombre_usuario=? AND activo=1";
        try (Connection con = ConexionBD.obtenerConexion();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, nombreUsuario);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    String hashGuardado = rs.getString("password_hash");
                    String hashIngresado = Seguridad.hashPassword(passwordPlano);
                    if (hashGuardado.equals(hashIngresado)) {
                        return mapear(rs);
                    }
                }
            }
        }
        return null;
    }

    private Usuario mapear(ResultSet rs) throws SQLException {
        Usuario u = new Usuario();
        u.setIdUsuario(rs.getInt("id_usuario"));
        u.setNombreUsuario(rs.getString("nombre_usuario"));
        u.setPasswordHash(rs.getString("password_hash"));
        u.setRol(rs.getString("rol"));
        u.setNombreMostrar(rs.getString("nombre_mostrar"));
        int idTec = rs.getInt("id_tecnico");
        u.setIdTecnico(rs.wasNull() ? null : idTec);
        u.setActivo(rs.getBoolean("activo"));
        return u;
    }
}
