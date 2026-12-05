package com.servitech.controlador;

import com.servitech.datos.UsuarioDAO;
import com.servitech.modelo.Usuario;
import java.sql.SQLException;

/** Controlador de autenticacion: valida credenciales y asigna el perfil (RQF04). */
public class LoginController {

    private final UsuarioDAO usuarioDAO = new UsuarioDAO();

    public Usuario iniciarSesion(String usuario, String passwordPlano) throws SQLException {
        if (usuario == null || usuario.isBlank() || passwordPlano == null || passwordPlano.isBlank()) {
            throw new IllegalArgumentException("Usuario y contrasena son obligatorios.");
        }
        return usuarioDAO.autenticar(usuario.trim(), passwordPlano);
    }
}
