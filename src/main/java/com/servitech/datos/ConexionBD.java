package com.servitech.datos;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.ResultSet;
import java.sql.Statement;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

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

    static long consultarProximoId(Connection con, String consultaTabla) throws SQLException {
        try (Statement consulta = con.createStatement()) {
            if (con.getMetaData().getDatabaseMajorVersion() >= 8
                    && !con.getMetaData().getDatabaseProductVersion().contains("MariaDB")) {
                consulta.execute("SET SESSION information_schema_stats_expiry = 0");
            }
            try (ResultSet tabla = consulta.executeQuery(consultaTabla)) {
                if (tabla.next()) {
                    long id = tabla.getLong("Auto_increment");
                    if (id > 0) return id;
                }
                throw new SQLException("No se pudo consultar el próximo identificador.");
            }
        }
    }

    public static Connection obtenerConexion() throws SQLException {
        Properties configuracion = new Properties();
        String usuario = System.getenv().getOrDefault("SERVITECH_DB_USER", USUARIO);
        String password = System.getenv().getOrDefault("SERVITECH_DB_PASSWORD", PASSWORD);
        Path archivo = Path.of(System.getenv().getOrDefault("LOCALAPPDATA", System.getProperty("user.home")), "ServiTech", "db.properties");
        if (Files.exists(archivo)) {
            try (java.io.InputStream entrada = Files.newInputStream(archivo)) {
                configuracion.load(entrada);
                usuario = configuracion.getProperty("usuario", usuario);
                password = configuracion.getProperty("contrasena", password);
            } catch (java.io.IOException ex) {
                throw new SQLException("No se pudo leer la configuracion de MySQL.", ex);
            }
        }
        return DriverManager.getConnection(System.getProperty("servitech.db.url", URL), usuario, password);
    }
}
