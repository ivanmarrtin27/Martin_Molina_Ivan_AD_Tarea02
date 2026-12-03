package org.iesalandalus.programacion.tallermecanico.modelo.negocio.mysql;

import org.iesalandalus.programacion.tallermecanico.modelo.TallerMecanicoExcepcion;
import org.iesalandalus.programacion.tallermecanico.modelo.dominio.*;
import org.iesalandalus.programacion.tallermecanico.modelo.negocio.ITrabajos;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public class Trabajos implements ITrabajos {

    private static final String CONSULTA_BASE = "SELECT c.nombre, c.dni, c.telefono, v.marca, v.modelo, v.matricula, t.fechaInicio, t.fechaFin, t.tipo, t.horas, t.precioMaterial FROM trabajos t INNER JOIN clientes c ON t.cliente = c.dni INNER JOIN vehiculos v ON t.vehiculo = v.matricula";

    private static Trabajos instancia;
    private Connection conexion;

    private Trabajos() {
    }

    static Trabajos getInstancia() {
        if (instancia == null) {
            instancia = new Trabajos();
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
    public List<Trabajo> get() {
        List<Trabajo> trabajos = new ArrayList<>();
        String consulta = CONSULTA_BASE;
        try (PreparedStatement sentencia = conexion.prepareStatement(consulta);
             ResultSet resultado = sentencia.executeQuery()) {
            while (resultado.next()) {
                Trabajo trabajo = getTrabajo(resultado);
                if (trabajo != null) {
                    trabajos.add(trabajo);
                }
            }
        } catch (SQLException e) {
            System.out.println(e.getMessage());
        }
        return trabajos;
    }

    @Override
    public List<Trabajo> get(Cliente cliente) {
        List<Trabajo> trabajosCliente = new ArrayList<>();
        String consulta = CONSULTA_BASE + " WHERE t.cliente = ?";
        try (PreparedStatement sentencia = conexion.prepareStatement(consulta)) {
            sentencia.setString(1, cliente.getDni());
            try (ResultSet resultado = sentencia.executeQuery()) {
                while (resultado.next()) {
                    Trabajo trabajo = getTrabajo(resultado);
                    if (trabajo != null) {
                        trabajosCliente.add(trabajo);
                    }
                }
            }
        } catch (SQLException e) {
            System.out.println(e.getMessage());
        }
        return trabajosCliente;
    }

    @Override
    public List<Trabajo> get(Vehiculo vehiculo) {
        List<Trabajo> trabajosVehiculo = new ArrayList<>();
        String consulta = CONSULTA_BASE + " WHERE t.vehiculo = ?";
        try (PreparedStatement sentencia = conexion.prepareStatement(consulta)) {
            sentencia.setString(1, vehiculo.matricula());
            try (ResultSet resultado = sentencia.executeQuery()) {
                while (resultado.next()) {
                    Trabajo trabajo = getTrabajo(resultado);
                    if (trabajo != null) {
                        trabajosVehiculo.add(trabajo);
                    }
                }
            }
        } catch (SQLException e) {
            System.out.println(e.getMessage());
        }
        return trabajosVehiculo;
    }

    @Override
    public Map<TipoTrabajo, Integer> getEstadisticasMensuales(LocalDate mes) {
        Objects.requireNonNull(mes, "El mes no puede ser nulo.");
        Map<TipoTrabajo, Integer> estadisticas = inicializarEstadisticas();
        for (Trabajo trabajo : get()) {
            LocalDate fecha = trabajo.getFechaInicio();
            if (fecha.getMonthValue() == mes.getMonthValue() && fecha.getYear() == mes.getYear()) {
                TipoTrabajo tipoTrabajo = TipoTrabajo.get(trabajo);
                estadisticas.put(tipoTrabajo, estadisticas.get(tipoTrabajo) + 1);
            }
        }
        return estadisticas;
    }

    private Map<TipoTrabajo, Integer> inicializarEstadisticas() {
        Map<TipoTrabajo, Integer> estadisticas = new EnumMap<>(TipoTrabajo.class);
        for (TipoTrabajo tipoTrabajo : TipoTrabajo.values()) {
            estadisticas.put(tipoTrabajo, 0);
        }
        return estadisticas;
    }

    private Trabajo getTrabajo(ResultSet resultado) throws SQLException {
        Trabajo trabajo = null;
        String nombre = resultado.getString("nombre");
        String dni = resultado.getString("dni");
        String telefono = resultado.getString("telefono");
        String marca = resultado.getString("marca");
        String modelo = resultado.getString("modelo");
        String matricula = resultado.getString("matricula");
        LocalDate fechaInicio = resultado.getDate("fechaInicio").toLocalDate();
        Date fechaFinSql = resultado.getDate("fechaFin");
        String tipo = resultado.getString("tipo");
        int horas = resultado.getInt("horas");
        if (resultado.wasNull()) {
            horas = 0;
        }
        float precioMaterial = resultado.getFloat("precioMaterial");
        if (resultado.wasNull()) {
            precioMaterial = 0;
        }
        Cliente cliente = new Cliente(nombre, dni, telefono);
        Vehiculo vehiculo = new Vehiculo(marca, modelo, matricula);
        try {
            if (TipoTrabajo.REVISION.toString().equals(tipo)) {
                trabajo = new Revision(cliente, vehiculo, fechaInicio);
            } else if (TipoTrabajo.MECANICO.toString().equals(tipo)) {
                trabajo = new Mecanico(cliente, vehiculo, fechaInicio);
                if (precioMaterial > 0) {
                    ((Mecanico) trabajo).anadirPrecioMaterial(precioMaterial);
                }
            } else {
                trabajo = null;
            }
            if (trabajo != null) {
                if (horas > 0) {
                    trabajo.anadirHoras(horas);
                }
                if (fechaFinSql != null) {
                    trabajo.cerrar(fechaFinSql.toLocalDate());
                }
            }
        } catch (TallerMecanicoExcepcion e) {
            System.out.println(e.getMessage());
            trabajo = null;
        }
        return trabajo;
    }

    @Override
    public void insertar(Trabajo trabajo) throws TallerMecanicoExcepcion {
        Objects.requireNonNull(trabajo, "No se puede insertar un trabajo nulo.");
        comprobarTrabajo(trabajo.getCliente(), trabajo.getVehiculo(), trabajo.getFechaInicio());
        String consulta = "INSERT INTO trabajos (cliente, vehiculo, fechaInicio, fechaFin, tipo, horas, precioMaterial) VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement sentencia = conexion.prepareStatement(consulta)) {
            sentencia.setString(1, trabajo.getCliente().getDni());
            sentencia.setString(2, trabajo.getVehiculo().matricula());
            sentencia.setDate(3, Date.valueOf(trabajo.getFechaInicio()));
            if (trabajo.estaCerrado()) {
                sentencia.setDate(4, Date.valueOf(trabajo.getFechaFin()));
            } else {
                sentencia.setNull(4, Types.DATE);
            }
            sentencia.setString(5, TipoTrabajo.get(trabajo).toString());
            if (trabajo.getHoras() > 0) {
                sentencia.setInt(6, trabajo.getHoras());
            } else {
                sentencia.setNull(6, Types.INTEGER);
            }
            if (trabajo instanceof Mecanico mecanico) {
                if (mecanico.getPrecioMaterial() > 0) {
                    sentencia.setFloat(7, mecanico.getPrecioMaterial());
                } else {
                    sentencia.setNull(7, Types.FLOAT);
                }
            } else {
                sentencia.setNull(7, Types.FLOAT);
            }
            sentencia.executeUpdate();
        } catch (SQLException e) {
            System.out.println(e.getMessage());
        }
    }

    private void comprobarTrabajo(Cliente cliente, Vehiculo vehiculo, LocalDate fechaInicio) throws TallerMecanicoExcepcion {
        for (Trabajo trabajo : get()) {
            if (!trabajo.estaCerrado()) {
                if (trabajo.getCliente().equals(cliente)) {
                    throw new TallerMecanicoExcepcion("El cliente tiene otro trabajo en curso.");
                } else if (trabajo.getVehiculo().equals(vehiculo)) {
                    throw new TallerMecanicoExcepcion("El vehículo está actualmente en el taller.");
                }
            } else {
                if (trabajo.getCliente().equals(cliente) && !fechaInicio.isAfter(trabajo.getFechaFin())) {
                    throw new TallerMecanicoExcepcion("El cliente tiene otro trabajo posterior.");
                } else if (trabajo.getVehiculo().equals(vehiculo) && !fechaInicio.isAfter(trabajo.getFechaFin())) {
                    throw new TallerMecanicoExcepcion("El vehículo tiene otro trabajo posterior.");
                }
            }
        }
    }

    @Override
    public Trabajo anadirHoras(Trabajo trabajo, int horas) throws TallerMecanicoExcepcion {
        Objects.requireNonNull(trabajo, "No puedo añadir horas a un trabajo nulo.");
        Trabajo trabajoEncontrado = getTrabajoAbierto(trabajo.getVehiculo());
        trabajoEncontrado.anadirHoras(horas);
        String consulta = "UPDATE trabajos SET horas = ? WHERE cliente = ? AND vehiculo = ? AND fechaInicio = ?";
        try (PreparedStatement sentencia = conexion.prepareStatement(consulta)) {
            sentencia.setInt(1, trabajoEncontrado.getHoras());
            sentencia.setString(2, trabajoEncontrado.getCliente().getDni());
            sentencia.setString(3, trabajoEncontrado.getVehiculo().matricula());
            sentencia.setDate(4, Date.valueOf(trabajoEncontrado.getFechaInicio()));
            sentencia.executeUpdate();
        } catch (SQLException e) {
            System.out.println(e.getMessage());
        }
        return trabajoEncontrado;
    }

    private Trabajo getTrabajoAbierto(Vehiculo vehiculo) throws TallerMecanicoExcepcion {
        Objects.requireNonNull(vehiculo, "No puedo operar sobre un vehículo nulo.");
        Trabajo trabajoEncontrado = null;
        String consulta = CONSULTA_BASE + " WHERE t.vehiculo = ? AND t.fechaFin IS NULL";
        try (PreparedStatement sentencia = conexion.prepareStatement(consulta)) {
            sentencia.setString(1, vehiculo.matricula());
            try (ResultSet resultado = sentencia.executeQuery()) {
                if (resultado.next()) {
                    trabajoEncontrado = getTrabajo(resultado);
                } else {
                    trabajoEncontrado = null;
                }
            }
        } catch (SQLException e) {
            System.out.println(e.getMessage());
        }
        if (trabajoEncontrado == null) {
            throw new TallerMecanicoExcepcion("No existe ningún trabajo abierto para dicho vehículo.");
        } else {
            return trabajoEncontrado;
        }
    }

    @Override
    public Trabajo anadirPrecioMaterial(Trabajo trabajo, float precioMaterial) throws TallerMecanicoExcepcion {
        Objects.requireNonNull(trabajo, "No puedo añadir precio del material a un trabajo nulo.");
        Trabajo trabajoEncontrado = getTrabajoAbierto(trabajo.getVehiculo());
        if (trabajoEncontrado instanceof Mecanico mecanico) {
            mecanico.anadirPrecioMaterial(precioMaterial);
            String consulta = "UPDATE trabajos SET precioMaterial = ? WHERE cliente = ? AND vehiculo = ? AND fechaInicio = ?";
            try (PreparedStatement sentencia = conexion.prepareStatement(consulta)) {
                sentencia.setFloat(1, mecanico.getPrecioMaterial());
                sentencia.setString(2, mecanico.getCliente().getDni());
                sentencia.setString(3, mecanico.getVehiculo().matricula());
                sentencia.setDate(4, Date.valueOf(mecanico.getFechaInicio()));
                sentencia.executeUpdate();
            } catch (SQLException e) {
                System.out.println(e.getMessage());
            }
        } else {
            throw new TallerMecanicoExcepcion("No se puede añadir precio al material para este tipo de trabajos.");
        }
        return trabajoEncontrado;
    }

    @Override
    public Trabajo cerrar(Trabajo trabajo, LocalDate fechaFin) throws TallerMecanicoExcepcion {
        Objects.requireNonNull(trabajo, "No puedo cerrar un trabajo nulo.");
        Trabajo trabajoEncontrado = getTrabajoAbierto(trabajo.getVehiculo());
        trabajoEncontrado.cerrar(fechaFin);
        String consulta = "UPDATE trabajos SET fechaFin = ? WHERE cliente = ? AND vehiculo = ? AND fechaInicio = ?";
        try (PreparedStatement sentencia = conexion.prepareStatement(consulta)) {
            sentencia.setDate(1, Date.valueOf(trabajoEncontrado.getFechaFin()));
            sentencia.setString(2, trabajoEncontrado.getCliente().getDni());
            sentencia.setString(3, trabajoEncontrado.getVehiculo().matricula());
            sentencia.setDate(4, Date.valueOf(trabajoEncontrado.getFechaInicio()));
            sentencia.executeUpdate();
        } catch (SQLException e) {
            System.out.println(e.getMessage());
        }
        return trabajoEncontrado;
    }

    @Override
    public Trabajo buscar(Trabajo trabajo) {
        Objects.requireNonNull(trabajo, "No se puede buscar un trabajo nulo.");
        Trabajo trabajoEncontrado = null;
        String consulta = CONSULTA_BASE + " WHERE t.cliente = ? AND t.vehiculo = ? AND t.fechaInicio = ?";
        try (PreparedStatement sentencia = conexion.prepareStatement(consulta)) {
            sentencia.setString(1, trabajo.getCliente().getDni());
            sentencia.setString(2, trabajo.getVehiculo().matricula());
            sentencia.setDate(3, Date.valueOf(trabajo.getFechaInicio()));
            try (ResultSet resultado = sentencia.executeQuery()) {
                if (resultado.next()) {
                    trabajoEncontrado = getTrabajo(resultado);
                } else {
                    trabajoEncontrado = null;
                }
            }
        } catch (SQLException e) {
            System.out.println(e.getMessage());
        }
        return trabajoEncontrado;
    }

    @Override
    public void borrar(Trabajo trabajo) throws TallerMecanicoExcepcion {
        Objects.requireNonNull(trabajo, "No se puede borrar un trabajo nulo.");
        if (buscar(trabajo) == null) {
            throw new TallerMecanicoExcepcion("No existe ningún trabajo igual.");
        } else {
            String consulta = "DELETE FROM trabajos WHERE cliente = ? AND vehiculo = ? AND fechaInicio = ?";
            try (PreparedStatement sentencia = conexion.prepareStatement(consulta)) {
                sentencia.setString(1, trabajo.getCliente().getDni());
                sentencia.setString(2, trabajo.getVehiculo().matricula());
                sentencia.setDate(3, Date.valueOf(trabajo.getFechaInicio()));
                sentencia.executeUpdate();
            } catch (SQLException e) {
                System.out.println(e.getMessage());
            }
        }
    }
}
