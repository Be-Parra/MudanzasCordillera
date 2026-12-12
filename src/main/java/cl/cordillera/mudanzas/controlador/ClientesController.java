package cl.cordillera.mudanzas.controlador;

import cl.cordillera.mudanzas.excepcion.PersistenciaException;
import cl.cordillera.mudanzas.excepcion.ReglaNegocioException;
import cl.cordillera.mudanzas.excepcion.ValidacionException;
import cl.cordillera.mudanzas.modelo.Cliente;
import cl.cordillera.mudanzas.repositorio.ClienteRepository;
import cl.cordillera.mudanzas.repositorio.ServicioRepository;
import cl.cordillera.mudanzas.util.AlertaUtil;
import cl.cordillera.mudanzas.util.ValidadorUtil;
import java.util.HashMap;
import java.util.Map;
import javafx.beans.binding.BooleanBinding;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Control;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.stage.Stage;

/**
 * CONTROLADOR de la vista secundaria Clientes.fxml: CRUD completo de clientes.
 */
public class ClientesController {

    @FXML private TextField txtBuscar;
    @FXML private TableView<Cliente> tablaClientes;
    @FXML private TableColumn<Cliente, String> colRut;
    @FXML private TableColumn<Cliente, String> colNombre;
    @FXML private TableColumn<Cliente, String> colTelefono;
    @FXML private TableColumn<Cliente, Integer> colServicios;
    @FXML private TextField txtRut;
    @FXML private TextField txtNombre;
    @FXML private TextField txtTelefono;
    @FXML private Button btnActualizar;
    @FXML private Button btnEliminar;
    @FXML private Label lblMensaje;

    private ClienteRepository clienteRepository;
    private ServicioRepository servicioRepository;
    private final ObservableList<Cliente> datos = FXCollections.observableArrayList();
    private FilteredList<Cliente> datosFiltrados;
    private final Map<String, Control> camposPorNombre = new HashMap<>();
    private boolean cambios = false; // se informa al controlador principal al cerrar

    @FXML
    private void initialize() {
        colRut.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getRut()));
        colNombre.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getNombreCompleto()));
        colTelefono.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getTelefono()));
        // Usa la sobrecarga listar(Cliente) del Repository
        colServicios.setCellValueFactory(c -> new SimpleIntegerProperty(
                servicioRepository == null ? 0 : servicioRepository.listar(c.getValue()).size()).asObject());

        datosFiltrados = new FilteredList<>(datos, c -> true);
        tablaClientes.setItems(datosFiltrados);
        tablaClientes.setPlaceholder(new Label("No hay clientes que coincidan."));

        // Filtrado dinámico por RUT o nombre
        txtBuscar.textProperty().addListener((obs, anterior, nuevo) -> {
            String texto = nuevo == null ? "" : nuevo.trim().toLowerCase();
            datosFiltrados.setPredicate(c -> texto.isEmpty()
                    || c.getRut().toLowerCase().contains(texto)
                    || c.getNombreCompleto().toLowerCase().contains(texto));
        });

        // Al seleccionar un cliente se cargan sus datos en el formulario
        tablaClientes.getSelectionModel().selectedItemProperty().addListener(
                (obs, anterior, seleccionado) -> cargarEnFormulario(seleccionado));

        BooleanBinding sinSeleccion = tablaClientes.getSelectionModel().selectedItemProperty().isNull();
        btnActualizar.disableProperty().bind(sinSeleccion);
        btnEliminar.disableProperty().bind(sinSeleccion);

        camposPorNombre.put("RUT", txtRut);
        camposPorNombre.put("Nombre", txtNombre);
        camposPorNombre.put("Teléfono", txtTelefono);
    }

    /** Recibe los Repository desde el controlador principal. */
    public void inicializar(ClienteRepository clienteRepository, ServicioRepository servicioRepository) {
        this.clienteRepository = clienteRepository;
        this.servicioRepository = servicioRepository;
        refrescar();
    }

    /** Indica al controlador principal si hubo cambios (para recargar servicios). */
    public boolean huboCambios() {
        return cambios;
    }

    private void refrescar() {
        datos.setAll(clienteRepository.listar());
        tablaClientes.refresh();
    }

    private void cargarEnFormulario(Cliente cliente) {
        limpiarErrores();
        if (cliente == null) {
            return;
        }
        txtRut.setText(cliente.getRut());
        txtRut.setDisable(true); // el RUT es la clave: no se edita
        txtNombre.setText(cliente.getNombreCompleto());
        txtTelefono.setText(cliente.getTelefono());
    }

    // ===================== Eventos =====================

    @FXML
    private void onAgregar() {
        limpiarErrores();
        try {
            String rut = ValidadorUtil.rut(txtRut.getText());
            Cliente nuevo = construirCliente(rut);
            clienteRepository.registrar(nuevo);
            cambios = true;
            refrescar();
            onLimpiar();
            lblMensaje.setText("Cliente " + nuevo.getNombreCompleto() + " registrado.");
        } catch (ValidacionException e) {
            marcarError(e.getCampo(), e.getMessage());
        } catch (ReglaNegocioException e) {
            marcarError("RUT", e.getMessage());
        } catch (PersistenciaException e) {
            AlertaUtil.error("Error de base de datos", e.getMessage());
        }
    }

    @FXML
    private void onActualizar() {
        Cliente seleccionado = tablaClientes.getSelectionModel().getSelectedItem();
        if (seleccionado == null) {
            return;
        }
        limpiarErrores();
        try {
            Cliente editado = construirCliente(seleccionado.getRut());
            clienteRepository.actualizar(editado);
            cambios = true;
            refrescar();
            onLimpiar();
            lblMensaje.setText("Cliente " + editado.getNombreCompleto() + " actualizado.");
        } catch (ValidacionException e) {
            marcarError(e.getCampo(), e.getMessage());
        } catch (PersistenciaException e) {
            AlertaUtil.error("Error de base de datos", e.getMessage());
        }
    }

    @FXML
    private void onEliminar() {
        Cliente seleccionado = tablaClientes.getSelectionModel().getSelectedItem();
        if (seleccionado == null || !AlertaUtil.confirmar("Eliminar cliente",
                "¿Eliminar al cliente " + seleccionado.getNombreCompleto() + "?")) {
            return;
        }
        try {
            clienteRepository.eliminar(seleccionado);
            cambios = true;
            refrescar();
            onLimpiar();
            lblMensaje.setText("Cliente eliminado.");
        } catch (PersistenciaException e) {
            // Ej: la clave foránea impide borrar un cliente que tiene servicios
            AlertaUtil.advertencia("No se pudo eliminar", e.getMessage());
        }
    }

    @FXML
    private void onLimpiar() {
        tablaClientes.getSelectionModel().clearSelection();
        txtRut.clear();
        txtRut.setDisable(false);
        txtNombre.clear();
        txtTelefono.clear();
        limpiarErrores();
    }

    @FXML
    private void onCerrar() {
        ((Stage) tablaClientes.getScene().getWindow()).close();
    }

    // ===================== Apoyo =====================

    private Cliente construirCliente(String rut) throws ValidacionException {
        String nombre = ValidadorUtil.texto(txtNombre.getText(), "Nombre", 3);
        String telefono = ValidadorUtil.telefono(txtTelefono.getText());
        return new Cliente(rut, nombre, telefono);
    }

    private void marcarError(String campo, String mensaje) {
        lblMensaje.setText(mensaje);
        lblMensaje.getStyleClass().add("texto-error");
        Control control = camposPorNombre.get(campo);
        if (control != null) {
            control.getStyleClass().add("campo-error");
            control.requestFocus();
        }
    }

    private void limpiarErrores() {
        lblMensaje.setText("");
        lblMensaje.getStyleClass().removeAll("texto-error");
        for (Control control : camposPorNombre.values()) {
            control.getStyleClass().removeAll("campo-error");
        }
    }
}
