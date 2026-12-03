package org.iesalandalus.programacion.tallermecanico.modelo.negocio.mysql;

import org.iesalandalus.programacion.tallermecanico.modelo.TallerMecanicoExcepcion;
import org.iesalandalus.programacion.tallermecanico.modelo.dominio.Vehiculo;
import org.iesalandalus.programacion.tallermecanico.modelo.negocio.IVehiculos;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class Vehiculos implements IVehiculos {

    private static Vehiculos instancia;
    private Connection conexion;

    private Vehiculos() {
    }

    static Vehiculos getInstancia() {
        if (instancia == null) {
            instancia = new Vehiculos();
        }
        return instancia;
    }

    @Override
    public void comenzar() {
        conexion = MySQL.establecerConexion();
    }

    @Override
    public void terminar() {
        MySQL.cerrarConexion(conexion);
        conexion = null;
    }

    @Override
    public List<Vehiculo> get() {
        List<Vehiculo> vehiculos = new ArrayList<>();
        String consulta = "SELECT marca, modelo, matricula FROM vehiculos";
        try (PreparedStatement sentencia = conexion.prepareStatement(consulta);
             ResultSet resultado = sentencia.executeQuery()) {
            while (resultado.next()) {
                String marca = resultado.getString("marca");
                String modelo = resultado.getString("modelo");
                String matricula = resultado.getString("matricula");
                vehiculos.add(new Vehiculo(marca, modelo, matricula));
            }
        } catch (SQLException e) {
            System.out.println(e.getMessage());
        }
        return vehiculos;
    }

    @Override
    public void insertar(Vehiculo vehiculo) throws TallerMecanicoExcepcion {
        Objects.requireNonNull(vehiculo, "No se puede insertar un vehículo nulo.");
        if (buscar(vehiculo) != null) {
            throw new TallerMecanicoExcepcion("Ya existe un vehículo con esa matrícula.");
        } else {
            String consulta = "INSERT INTO vehiculos (marca, modelo, matricula) VALUES (?, ?, ?)";
            try (PreparedStatement sentencia = conexion.prepareStatement(consulta)) {
                sentencia.setString(1, vehiculo.marca());
                sentencia.setString(2, vehiculo.modelo());
                sentencia.setString(3, vehiculo.matricula());
                sentencia.executeUpdate();
            } catch (SQLException e) {
                System.out.println(e.getMessage());
            }
        }
    }

    @Override
    public Vehiculo buscar(Vehiculo vehiculo) {
        Objects.requireNonNull(vehiculo, "No se puede buscar un vehículo nulo.");
        Vehiculo vehiculoEncontrado = null;
        String consulta = "SELECT marca, modelo, matricula FROM vehiculos WHERE matricula = ?";
        try (PreparedStatement sentencia = conexion.prepareStatement(consulta)) {
            sentencia.setString(1, vehiculo.matricula());
            try (ResultSet resultado = sentencia.executeQuery()) {
                if (resultado.next()) {
                    String marca = resultado.getString("marca");
                    String modelo = resultado.getString("modelo");
                    String matricula = resultado.getString("matricula");
                    vehiculoEncontrado = new Vehiculo(marca, modelo, matricula);
                } else {
                    vehiculoEncontrado = null;
                }
            }
        } catch (SQLException e) {
            System.out.println(e.getMessage());
        }
        return vehiculoEncontrado;
    }

    @Override
    public void borrar(Vehiculo vehiculo) throws TallerMecanicoExcepcion {
        Objects.requireNonNull(vehiculo, "No se puede borrar un vehículo nulo.");
        if (buscar(vehiculo) == null) {
            throw new TallerMecanicoExcepcion("No existe ningún vehículo con esa matrícula.");
        } else {
            if (tieneTrabajos(vehiculo)) {
                throw new TallerMecanicoExcepcion("No se puede borrar un vehículo que tiene trabajos.");
            } else {
                String consulta = "DELETE FROM vehiculos WHERE matricula = ?";
                try (PreparedStatement sentencia = conexion.prepareStatement(consulta)) {
                    sentencia.setString(1, vehiculo.matricula());
                    sentencia.executeUpdate();
                } catch (SQLException e) {
                    System.out.println(e.getMessage());
                }
            }
        }
    }

    private boolean tieneTrabajos(Vehiculo vehiculo) {
        boolean tiene = false;
        String consulta = "SELECT COUNT(*) FROM trabajos WHERE vehiculo = ?";
        try (PreparedStatement sentencia = conexion.prepareStatement(consulta)) {
            sentencia.setString(1, vehiculo.matricula());
            try (ResultSet resultado = sentencia.executeQuery()) {
                if (resultado.next()) {
                    if (resultado.getInt(1) > 0) {
                        tiene = true;
                    } else {
                        tiene = false;
                    }
                } else {
                    tiene = false;
                }
            }
        } catch (SQLException e) {
            System.out.println(e.getMessage());
        }
        return tiene;
    }
}
