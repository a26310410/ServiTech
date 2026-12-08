package com.servitech.controlador;

import com.servitech.datos.ClienteDAO;
import com.servitech.modelo.Cliente;
import com.servitech.util.Validaciones;
import java.sql.SQLException;
import java.util.List;

/** Controlador de clientes: valida datos antes de delegar al modelo/DAO (RQF01-RQF03). */
public class ClienteController {

    private final ClienteDAO clienteDAO = new ClienteDAO();

    public long consultarProximoId() throws SQLException {
        return clienteDAO.consultarProximoId();
    }

    public void guardar(Cliente cliente) throws SQLException {
        validar(cliente);
        if (cliente.getIdCliente() == 0) {
            cliente.registrarCliente();
        } else {
            cliente.actualizarDatos();
        }
    }

    public void eliminar(int idCliente) throws SQLException {
        clienteDAO.eliminar(idCliente);
    }

    public List<Cliente> listar() throws SQLException {
        return clienteDAO.listarTodos();
    }

    public List<Cliente> buscar(String texto) throws SQLException {
        if (texto == null || texto.isBlank()) return listar();
        return clienteDAO.buscar(texto.trim());
    }

    private void validar(Cliente c) {
        if (c == null) throw new IllegalArgumentException("Captura los datos del cliente.");
        c.setNombreCompleto(Validaciones.nombre(c.getNombreCompleto(), "El nombre", 150));
        c.setTelefono(Validaciones.telefono(c.getTelefono()));
        c.setCorreo(Validaciones.correo(c.getCorreo()));
    }
}
