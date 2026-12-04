package org.iesalandalus.programacion.tallermecanico.modelo.negocio.mysql;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public class MySQL {

    private static final String HOST = "44.223.60.143:3306";
    private static final String BBDD = "tallerMecanico";
    private static final String USUARIO = "root";
    private static final String CONTRASENA = "root";

    private static Connection conexion = null;

    private MySQL() {
    }

    public static Connection establecerConexion() {
        if (conexion != null) {
            return conexion;
        } else {
            try {
                conexion = DriverManager.getConnection("jdbc:mysql://" + HOST + "/" + BBDD, USUARIO, CONTRASENA);
                System.out.println("Conexión a la base de datos realizada correctamente");
            } catch (SQLException e) {
                System.out.println("ERROR MySQL: " + e.toString());
            }
            return conexion;
        }
    }

    public static void cerrarConexion() {
        try {
            if (conexion != null) {
                conexion.close();
                conexion = null;
                System.out.println("Conexión a la base de datos cerrada correctamente");
            }
        } catch (SQLException e) {
            System.out.println("ERROR MySQL: " + e.toString());
        }
    }
}
