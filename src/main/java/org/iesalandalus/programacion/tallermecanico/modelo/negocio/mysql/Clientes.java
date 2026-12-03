package org.iesalandalus.programacion.tallermecanico.modelo.negocio.mysql;

import org.iesalandalus.programacion.tallermecanico.modelo.TallerMecanicoExcepcion;
import org.iesalandalus.programacion.tallermecanico.modelo.dominio.Cliente;
import org.iesalandalus.programacion.tallermecanico.modelo.negocio.IClientes;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class Clientes implements IClientes {

    private static Clientes instancia;
    private Connection conexion;

    private Clientes() {
    }

    static Clientes getInstancia() {
        if (instancia == null) {
            instancia = new Clientes();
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
    public List<Cliente> get() {
        List<Cliente> clientes = new ArrayList<>();
        String consulta = "SELECT nombre, dni, telefono FROM clientes";
        try (PreparedStatement sentencia = conexion.prepareStatement(consulta);
             ResultSet resultado = sentencia.executeQuery()) {
            while (resultado.next()) {
                String nombre = resultado.getString("nombre");
                String dni = resultado.getString("dni");
                String telefono = resultado.getString("telefono");
                clientes.add(new Cliente(nombre, dni, telefono));
            }
        } catch (SQLException e) {
            System.out.println(e.getMessage());
        }
        return clientes;
    }

    @Override
    public void insertar(Cliente cliente) throws TallerMecanicoExcepcion {
        Objects.requireNonNull(cliente, "No se puede insertar un cliente nulo.");
        if (buscar(cliente) != null) {
            throw new TallerMecanicoExcepcion("Ya existe un cliente con ese DNI.");
        } else {
            String consulta = "INSERT INTO clientes (nombre, dni, telefono) VALUES (?, ?, ?)";
            try (PreparedStatement sentencia = conexion.prepareStatement(consulta)) {
                sentencia.setString(1, cliente.getNombre());
                sentencia.setString(2, cliente.getDni());
                sentencia.setString(3, cliente.getTelefono());
                sentencia.executeUpdate();
            } catch (SQLException e) {
                System.out.println(e.getMessage());
            }
        }
    }

    @Override
    public Cliente modificar(Cliente cliente, String nombre, String telefono) throws TallerMecanicoExcepcion {
        Objects.requireNonNull(cliente, "No se puede modificar un cliente nulo.");
        Cliente clienteEncontrado = buscar(cliente);
        if (clienteEncontrado == null) {
            throw new TallerMecanicoExcepcion("No existe ningún cliente con ese DNI.");
        } else {
            if (nombre != null && !nombre.isBlank()) {
                clienteEncontrado.setNombre(nombre);
            }
            if (telefono != null && !telefono.isBlank()) {
                clienteEncontrado.setTelefono(telefono);
            }
            String consulta = "UPDATE clientes SET nombre = ?, telefono = ? WHERE dni = ?";
            try (PreparedStatement sentencia = conexion.prepareStatement(consulta)) {
                sentencia.setString(1, clienteEncontrado.getNombre());
                sentencia.setString(2, clienteEncontrado.getTelefono());
                sentencia.setString(3, clienteEncontrado.getDni());
                sentencia.executeUpdate();
            } catch (SQLException e) {
                System.out.println(e.getMessage());
            }
        }
        return clienteEncontrado;
    }

    @Override
    public Cliente buscar(Cliente cliente) {
        Objects.requireNonNull(cliente, "No se puede buscar un cliente nulo.");
        Cliente clienteEncontrado = null;
        String consulta = "SELECT nombre, dni, telefono FROM clientes WHERE dni = ?";
        try (PreparedStatement sentencia = conexion.prepareStatement(consulta)) {
            sentencia.setString(1, cliente.getDni());
            try (ResultSet resultado = sentencia.executeQuery()) {
                if (resultado.next()) {
                    String nombre = resultado.getString("nombre");
                    String dni = resultado.getString("dni");
                    String telefono = resultado.getString("telefono");
                    clienteEncontrado = new Cliente(nombre, dni, telefono);
                } else {
                    clienteEncontrado = null;
                }
            }
        } catch (SQLException e) {
            System.out.println(e.getMessage());
        }
        return clienteEncontrado;
    }

    @Override
    public void borrar(Cliente cliente) throws TallerMecanicoExcepcion {
        Objects.requireNonNull(cliente, "No se puede borrar un cliente nulo.");
        if (buscar(cliente) == null) {
            throw new TallerMecanicoExcepcion("No existe ningún cliente con ese DNI.");
        } else {
            if (tieneTrabajos(cliente)) {
                throw new TallerMecanicoExcepcion("No se puede borrar un cliente que tiene trabajos.");
            } else {
                String consulta = "DELETE FROM clientes WHERE dni = ?";
                try (PreparedStatement sentencia = conexion.prepareStatement(consulta)) {
                    sentencia.setString(1, cliente.getDni());
                    sentencia.executeUpdate();
                } catch (SQLException e) {
                    System.out.println(e.getMessage());
                }
            }
        }
    }

    private boolean tieneTrabajos(Cliente cliente) {
        boolean tiene = false;
        String consulta = "SELECT COUNT(*) FROM trabajos WHERE cliente = ?";
        try (PreparedStatement sentencia = conexion.prepareStatement(consulta)) {
            sentencia.setString(1, cliente.getDni());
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
