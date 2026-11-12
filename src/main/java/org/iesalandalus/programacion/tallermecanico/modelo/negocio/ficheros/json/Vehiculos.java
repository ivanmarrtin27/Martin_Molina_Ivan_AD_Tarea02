package org.iesalandalus.programacion.tallermecanico.modelo.negocio.ficheros.json;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.iesalandalus.programacion.tallermecanico.modelo.TallerMecanicoExcepcion;
import org.iesalandalus.programacion.tallermecanico.modelo.dominio.Vehiculo;
import org.iesalandalus.programacion.tallermecanico.modelo.negocio.IVehiculos;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class Vehiculos implements IVehiculos {

    private static final String FICHERO_VEHICULOS = String.format("%s%s%s%s%s%s%s", "datos", File.separator, "ficheros", File.separator, "json", File.separator, "vehiculos.json");
    private static final ObjectMapper mapper = new ObjectMapper();
    private static Vehiculos instancia;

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
    }

    @Override
    public void terminar() {
    }

    private List<Vehiculo> leer() {
        List<Vehiculo> listaVehiculos = new ArrayList<>();
        File file = new File(FICHERO_VEHICULOS);
        if (!file.exists()) {
            return listaVehiculos;
        }
        try {
            JsonNode rootNode = mapper.readTree(file);
            if (rootNode != null && rootNode.isArray()) {
                return mapper.convertValue(rootNode, new TypeReference<List<Vehiculo>>() {
                });
            }
            if (rootNode != null && rootNode.isObject()) {
                Vehiculo vehiculo = mapper.convertValue(rootNode, Vehiculo.class);
                listaVehiculos.add(vehiculo);
                return listaVehiculos;
            }
        } catch (IOException e) {
            System.out.println(e.getMessage());
        }
        return listaVehiculos;
    }

    private void escribir(List<Vehiculo> vehiculos) {
        try {
            File file = new File(FICHERO_VEHICULOS);
            File carpeta = file.getParentFile();
            if (carpeta != null && !carpeta.exists()) {
                carpeta.mkdirs();
            }
            if (vehiculos.size() == 1) {
                mapper.writerWithDefaultPrettyPrinter().writeValue(file, vehiculos.get(0));
            } else {
                mapper.writerWithDefaultPrettyPrinter().writeValue(file, vehiculos);
            }
        } catch (IOException e) {
            System.out.println(e.getMessage());
        }
    }

    @Override
    public List<Vehiculo> get() {
        return new ArrayList<>(leer());
    }

    @Override
    public void insertar(Vehiculo vehiculo) throws TallerMecanicoExcepcion {
        Objects.requireNonNull(vehiculo, "No se puede insertar un vehículo nulo.");
        List<Vehiculo> vehiculos = leer();
        if (vehiculos.contains(vehiculo)) {
            throw new TallerMecanicoExcepcion("Ya existe un vehículo con esa matrícula.");
        }
        vehiculos.add(vehiculo);
        escribir(vehiculos);
    }

    @Override
    public Vehiculo buscar(Vehiculo vehiculo) {
        Objects.requireNonNull(vehiculo, "No se puede buscar un vehículo nulo.");
        List<Vehiculo> vehiculos = leer();
        int indice = vehiculos.indexOf(vehiculo);
        return (indice == -1) ? null : vehiculos.get(indice);
    }

    @Override
    public void borrar(Vehiculo vehiculo) throws TallerMecanicoExcepcion {
        Objects.requireNonNull(vehiculo, "No se puede borrar un vehículo nulo.");
        List<Vehiculo> vehiculos = leer();
        if (!vehiculos.contains(vehiculo)) {
            throw new TallerMecanicoExcepcion("No existe ningún vehículo con esa matrícula.");
        }
        vehiculos.remove(vehiculo);
        escribir(vehiculos);
    }
}
