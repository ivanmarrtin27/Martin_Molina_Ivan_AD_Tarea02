package org.iesalandalus.programacion.tallermecanico.modelo.negocio.ficheros.json;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.iesalandalus.programacion.tallermecanico.modelo.TallerMecanicoExcepcion;
import org.iesalandalus.programacion.tallermecanico.modelo.dominio.Cliente;
import org.iesalandalus.programacion.tallermecanico.modelo.negocio.IClientes;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class Clientes implements IClientes {

    private static final String FICHERO_CLIENTES = String.format("%s%s%s%s%s%s%s", "datos", File.separator, "ficheros", File.separator, "json", File.separator, "clientes.json");
    private static final ObjectMapper mapper = new ObjectMapper();
    private static Clientes instancia;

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
    }

    @Override
    public void terminar() {
    }

    private List<Cliente> leer() {
        List<Cliente> listaClientes = new ArrayList<>();
        File file = new File(FICHERO_CLIENTES);
        if (!file.exists()) {
            return listaClientes;
        }
        try {
            JsonNode rootNode = mapper.readTree(file);
            if (rootNode != null && rootNode.isArray()) {
                return mapper.convertValue(rootNode, new TypeReference<List<Cliente>>() {
                });
            }
            if (rootNode != null && rootNode.isObject()) {
                Cliente cliente = mapper.convertValue(rootNode, Cliente.class);
                listaClientes.add(cliente);
                return listaClientes;
            }
        } catch (IOException e) {
            System.out.println(e.getMessage());
        }
        return listaClientes;
    }

    private void escribir(List<Cliente> clientes) {
        try {
            File file = new File(FICHERO_CLIENTES);
            File carpeta = file.getParentFile();
            if (carpeta != null && !carpeta.exists()) {
                carpeta.mkdirs();
            }
            // Si solo hay uno, se escribe como objeto; si hay varios, como lista
            if (clientes.size() == 1) {
                mapper.writerWithDefaultPrettyPrinter().writeValue(file, clientes.get(0));
            } else {
                mapper.writerWithDefaultPrettyPrinter().writeValue(file, clientes);
            }
        } catch (IOException e) {
            System.out.println(e.getMessage());
        }
    }

    @Override
    public List<Cliente> get() {
        return new ArrayList<>(leer());
    }

    @Override
    public void insertar(Cliente cliente) throws TallerMecanicoExcepcion {
        Objects.requireNonNull(cliente, "No se puede insertar un cliente nulo.");
        List<Cliente> clientes = leer();
        if (clientes.contains(cliente)) {
            throw new TallerMecanicoExcepcion("Ya existe un cliente con ese DNI.");
        }
        clientes.add(cliente);
        escribir(clientes);
    }

    @Override
    public Cliente modificar(Cliente cliente, String nombre, String telefono) throws TallerMecanicoExcepcion {
        Objects.requireNonNull(cliente, "No se puede modificar un cliente nulo.");
        List<Cliente> clientes = leer();
        Cliente clienteEncontrado = null;
        for (Cliente c : clientes) {
            if (c.equals(cliente)) {
                clienteEncontrado = c;
                if (nombre != null && !nombre.isBlank()) {
                    c.setNombre(nombre);
                }
                if (telefono != null && !telefono.isBlank()) {
                    c.setTelefono(telefono);
                }
                break;
            }
        }
        if (clienteEncontrado == null) {
            throw new TallerMecanicoExcepcion("No existe ningún cliente con ese DNI.");
        }
        escribir(clientes);
        return clienteEncontrado;
    }

    @Override
    public Cliente buscar(Cliente cliente) {
        Objects.requireNonNull(cliente, "No se puede buscar un cliente nulo.");
        List<Cliente> clientes = leer();
        int indice = clientes.indexOf(cliente);
        return (indice == -1) ? null : clientes.get(indice);
    }

    @Override
    public void borrar(Cliente cliente) throws TallerMecanicoExcepcion {
        Objects.requireNonNull(cliente, "No se puede borrar un cliente nulo.");
        List<Cliente> clientes = leer();
        if (!clientes.contains(cliente)) {
            throw new TallerMecanicoExcepcion("No existe ningún cliente con ese DNI.");
        }
        clientes.remove(cliente);
        escribir(clientes);
    }
}
