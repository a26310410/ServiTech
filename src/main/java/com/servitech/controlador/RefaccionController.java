package com.servitech.controlador;

import com.servitech.datos.RefaccionDAO;
import com.servitech.modelo.Refaccion;
import java.sql.SQLException;
import java.util.List;

/** Controlador de inventario de refacciones (RQF18-RQF21). */
public class RefaccionController {

    private final RefaccionDAO refaccionDAO = new RefaccionDAO();

    public void guardar(Refaccion r) throws SQLException {
        validar(r);
        if (r.getIdRefaccion() == 0) {
            refaccionDAO.insertar(r);
        } else {
            refaccionDAO.actualizar(r);
        }
    }

    public void eliminar(int idRefaccion) throws SQLException {
        refaccionDAO.eliminar(idRefaccion);
    }

    public List<Refaccion> listar() throws SQLException {
        return refaccionDAO.listarTodos();
    }

    public List<Refaccion> listarBajoMinimo() throws SQLException {
        return refaccionDAO.listarBajoMinimo();
    }

    private void validar(Refaccion r) {
        if (r.getNombre() == null || r.getNombre().isBlank()) {
            throw new IllegalArgumentException("El nombre de la refaccion es obligatorio.");
        }
        if (r.getPrecioVenta() < 0) {
            throw new IllegalArgumentException("El precio no puede ser negativo.");
        }
        if (r.getStockActual() < 0 || r.getStockMinimo() < 0) {
            throw new IllegalArgumentException("El stock no puede ser negativo.");
        }
    }
}
