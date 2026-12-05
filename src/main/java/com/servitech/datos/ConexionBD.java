package com.servitech.datos;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/**
 * Clase encargada de abrir conexiones hacia la base de datos MySQL.
 *
 * IMPORTANTE: edita URL, USUARIO y PASSWORD con los datos de tu propio
 * servidor MySQL local antes de ejecutar la aplicacion.
 */
public class ConexionBD {

    private static final String URL =
            "jdbc:mysql://localhost:3306/servitech_taller?useSSL=false&serverTimezone=America/Mexico_City&allowPublicKeyRetrieval=true";
    private static final String USUARIO = "root";
    private static final String PASSWORD = "";

    static {
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
        } catch (ClassNotFoundException e) {
            System.err.println("No se encontro el driver JDBC de MySQL (mysql-connector-j). "
                    + "Verifica la dependencia en el pom.xml o agrega el .jar a las librerias del proyecto.");
        }
    }

    private ConexionBD() { }

    public static Connection obtenerConexion() throws SQLException {
        return DriverManager.getConnection(URL, USUARIO, PASSWORD);
    }
}
