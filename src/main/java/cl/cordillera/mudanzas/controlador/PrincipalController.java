package cl.cordillera.mudanzas.controlador;

import cl.cordillera.mudanzas.excepcion.PersistenciaException;
import cl.cordillera.mudanzas.excepcion.ReglaNegocioException;
import cl.cordillera.mudanzas.modelo.Asegurable;
import cl.cordillera.mudanzas.modelo.EstadoServicio;
import cl.cordillera.mudanzas.modelo.Flete;
import cl.cordillera.mudanzas.modelo.Mudanza;
import cl.cordillera.mudanzas.modelo.Servicio;
import cl.cordillera.mudanzas.repositorio.ClienteRepository;
import cl.cordillera.mudanzas.repositorio.ServicioRepository;
import cl.cordillera.mudanzas.util.AlertaUtil;
import cl.cordillera.mudanzas.util.FormatoUtil;
import java.io.IOException;
import javafx.beans.binding.BooleanBinding;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.collections.transformation.SortedList;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.stage.Modality;
import javafx.stage.Stage;

/**
 * CONTROLADOR de la vista principal (Principal.fxml).
 * Recibe los eventos de la vista, pide los datos al Repository y actualiza la tabla.
 * No conoce el DAO ni SQL: solo habla con los Repository.
 */
public class PrincipalController {

    private static final String RUTA_VISTAS = "/cl/cordillera/mudanzas/vista/";
    private static final String TODOS = "Todos";

    // ===== Componentes inyectados desde el FXML (mismo nombre que su fx:id) =====
    @FXML private TextField txtBuscar;
    @FXML private ComboBox<String> cmbFiltroTipo;
    @FXML private ComboBox<String> cmbFiltroEstado;
    @FXML private TableView<Servicio> tablaServicios;
    @FXML private TableColumn<Servicio, String> colCodigo;
    @FXML private TableColumn<Servicio, String> colTipo;
    @FXML private TableColumn<Servicio, String> colCliente;
    @FXML private TableColumn<Servicio, String> colRut;
    @FXML private TableColumn<Servicio, Integer> colDistancia;
    @FXML private TableColumn<Servicio, String> colDetalle;
    @FXML private TableColumn<Servicio, String> colSeguro;
    @FXML private TableColumn<Servicio, String> colEstado;
    @FXML private TableColumn<Servicio, Integer> colCosto;
    @FXML private Button btnEditar;
    @FXML private Button btnEliminar;
    @FXML private Button btnAvanzar;
    @FXML private Label lblResumen;
    @FXML private Label lblMudanzas;
    @FXML private Label lblFletes;
    @FXML private Label lblIngresos;
    @FXML private Label lblMensaje;

    private ServicioRepository servicioRepository;
    private ClienteRepository clienteRepository;

    // Colección OBSERVABLE: la tabla se redibuja sola cuando esta lista cambia
    private final ObservableList<Servicio> datos = FXCollections.observableArrayList();
    private FilteredList<Servicio> datosFiltrados; // "vista" filtrada de la lista anterior

    /**
     * Método de inicialización: FXMLLoader lo llama automáticamente después de
     * inyectar los @FXML. Configura el estado inicial de la vista.
     */
    @FXML
    private void initialize() {
        configurarColumnas();

        // observableArrayList -> FilteredList (búsqueda) -> SortedList (orden por columna) -> TableView
        datosFiltrados = new FilteredList<>(datos, s -> true);
        SortedList<Servicio> datosOrdenados = new SortedList<>(datosFiltrados);
        datosOrdenados.comparatorProperty().bind(tablaServicios.comparatorProperty());
        tablaServicios.setItems(datosOrdenados);
        tablaServicios.setPlaceholder(new Label("No hay servicios que coincidan con la búsqueda."));

        cmbFiltroTipo.getItems().addAll(TODOS, "Mudanza", "Flete");
        cmbFiltroTipo.setValue(TODOS);
        cmbFiltroEstado.getItems().add(TODOS);
        for (EstadoServicio estado : EstadoServicio.values()) {
            cmbFiltroEstado.getItems().add(estado.getNombre());
        }
        cmbFiltroEstado.setValue(TODOS);

        // FILTRADO DINÁMICO: cada vez que cambia el texto o un combo se vuelve a filtrar (sin botón)
        txtBuscar.textProperty().addListener((obs, anterior, nuevo) -> aplicarFiltros());
        cmbFiltroTipo.valueProperty().addListener((obs, anterior, nuevo) -> aplicarFiltros());
        cmbFiltroEstado.valueProperty().addListener((obs, anterior, nuevo) -> aplicarFiltros());

        // Editar / Eliminar / Avanzar solo se habilitan si hay una fila seleccionada
        BooleanBinding sinSeleccion = tablaServicios.getSelectionModel().selectedItemProperty().isNull();
        btnEditar.disableProperty().bind(sinSeleccion);
        btnEliminar.disableProperty().bind(sinSeleccion);
        btnAvanzar.disableProperty().bind(sinSeleccion);

        // Doble clic en una fila = editar
        tablaServicios.setRowFactory(tabla -> {
            TableRow<Servicio> fila = new TableRow<>();
            fila.setOnMouseClicked(evento -> {
                if (evento.getClickCount() == 2 && !fila.isEmpty()) {
                    abrirFormulario(fila.getItem());
                }
            });
            return fila;
        });
    }

    /** Lo llama App después de cargar la vista: recibe los Repository y muestra los datos. */
    public void setRepositorios(ServicioRepository servicioRepository, ClienteRepository clienteRepository) {
        this.servicioRepository = servicioRepository;
        this.clienteRepository = clienteRepository;
        refrescarTabla();
    }

    /** Indica qué atributo del objeto muestra cada columna. */
    private void configurarColumnas() {
        colCodigo.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getCodigo()));
        colTipo.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getTipo()));
        colCliente.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getCliente().getNombreCompleto()));
        colRut.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getCliente().getRut()));
        colDistancia.setCellValueFactory(c -> new SimpleIntegerProperty(c.getValue().getDistanciaKm()).asObject());
        colDetalle.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getDetalle()));     // polimórfico
        colSeguro.setCellValueFactory(c -> new SimpleStringProperty(textoSeguro(c.getValue())));
        colEstado.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getEstado().getNombre()));
        colCosto.setCellValueFactory(c -> new SimpleIntegerProperty(c.getValue().calcularCosto()).asObject()); // polimórfico

        // Celda personalizada: muestra el costo con formato $148.000 pero ordena como número
        colCosto.setCellFactory(columna -> new TableCell<>() {
            @Override
            protected void updateItem(Integer costo, boolean vacia) {
                super.updateItem(costo, vacia);
                setText(vacia || costo == null ? null : FormatoUtil.pesos(costo));
            }
        });

        // Celda personalizada: color según el estado (clases CSS en estilos.css)
        colEstado.setCellFactory(columna -> new TableCell<>() {
            @Override
            protected void updateItem(String estado, boolean vacia) {
                super.updateItem(estado, vacia);
                getStyleClass().removeAll("estado-solicitado", "estado-programado", "estado-en-ruta", "estado-completado");
                if (vacia || estado == null) {
                    setText(null);
                } else {
                    setText(estado);
                    getStyleClass().add("estado-" + estado.toLowerCase().replace(" ", "-"));
                }
            }
        });
    }

    /** Usa la INTERFAZ: cualquier servicio Asegurable responde isConSeguro(). */
    private String textoSeguro(Servicio servicio) {
        if (servicio instanceof Asegurable) {
            return ((Asegurable) servicio).isConSeguro() ? "Sí" : "No";
        }
        return "No aplica";
    }

    // ===================== Filtrado y resumen =====================

    private void aplicarFiltros() {
        String texto = txtBuscar.getText() == null ? "" : txtBuscar.getText().trim().toLowerCase();
        String tipo = cmbFiltroTipo.getValue() == null ? TODOS : cmbFiltroTipo.getValue();
        String estado = cmbFiltroEstado.getValue() == null ? TODOS : cmbFiltroEstado.getValue();

        // El predicado decide qué filas se muestran; la tabla se actualiza al instante
        datosFiltrados.setPredicate(s ->
                coincideTexto(s, texto)
                && (TODOS.equals(tipo) || s.getTipo().equals(tipo))
                && (TODOS.equals(estado) || s.getEstado().getNombre().equals(estado)));
        actualizarResumen();
    }

    /** Busca en varios atributos: código, cliente, RUT y detalle. */
    private boolean coincideTexto(Servicio s, String texto) {
        if (texto.isEmpty()) {
            return true;
        }
        return s.getCodigo().toLowerCase().contains(texto)
                || s.getCliente().getNombreCompleto().toLowerCase().contains(texto)
                || s.getCliente().getRut().toLowerCase().contains(texto)
                || s.getDetalle().toLowerCase().contains(texto);
    }

    private void refrescarTabla() {
        datos.setAll(servicioRepository.listar()); // reemplaza el contenido de la lista observable
        tablaServicios.refresh();
        actualizarResumen();
    }

    private void actualizarResumen() {
        lblResumen.setText("Mostrando " + datosFiltrados.size() + " de " + datos.size() + " servicios");
        if (servicioRepository != null) {
            lblMudanzas.setText("Mudanzas activas: " + servicioRepository.contarActivosDelTipo(Mudanza.class)
                    + " / " + Mudanza.MAX_ACTIVAS);
            lblFletes.setText("Fletes activos: " + servicioRepository.contarActivosDelTipo(Flete.class)
                    + " / " + Flete.MAX_ACTIVOS);
            lblIngresos.setText("Total registrado: " + FormatoUtil.pesos(servicioRepository.calcularIngresoTotal()));
        }
    }

    private void mostrarMensaje(String mensaje) {
        lblMensaje.setText(mensaje);
    }

    // ===================== Manejadores de eventos (onAction del FXML) =====================

    @FXML
    private void onNuevo() {
        abrirFormulario(null);
    }

    @FXML
    private void onEditar() {
        Servicio seleccionado = tablaServicios.getSelectionModel().getSelectedItem();
        if (seleccionado != null) {
            abrirFormulario(seleccionado);
        }
    }

    @FXML
    private void onEliminar() {
        Servicio seleccionado = tablaServicios.getSelectionModel().getSelectedItem();
        if (seleccionado == null) {
            return;
        }
        boolean confirma = AlertaUtil.confirmar("Eliminar servicio",
                "¿Eliminar el servicio " + seleccionado.getCodigo() + " de "
                + seleccionado.getCliente().getNombreCompleto() + "?\nEsta acción no se puede deshacer.");
        if (!confirma) {
            return;
        }
        try {
            servicioRepository.eliminar(seleccionado);
            refrescarTabla();
            mostrarMensaje("Servicio " + seleccionado.getCodigo() + " eliminado.");
        } catch (PersistenciaException e) {
            AlertaUtil.error("Error de base de datos", e.getMessage());
        }
    }

    @FXML
    private void onAvanzarEstado() {
        Servicio seleccionado = tablaServicios.getSelectionModel().getSelectedItem();
        if (seleccionado == null) {
            return;
        }
        try {
            EstadoServicio nuevo = servicioRepository.avanzarEstado(seleccionado);
            refrescarTabla();
            tablaServicios.getSelectionModel().select(seleccionado);
            mostrarMensaje("Servicio " + seleccionado.getCodigo() + " pasó a estado " + nuevo.getNombre() + ".");
        } catch (ReglaNegocioException e) {           // regla: ya está Completado
            AlertaUtil.advertencia("Regla de negocio", e.getMessage());
        } catch (PersistenciaException e) {           // falla de la base de datos
            AlertaUtil.error("Error de base de datos", e.getMessage());
        }
    }

    @FXML
    private void onLimpiarFiltros() {
        txtBuscar.clear();
        cmbFiltroTipo.setValue(TODOS);
        cmbFiltroEstado.setValue(TODOS);
    }

    @FXML
    private void onRecargar() {
        try {
            clienteRepository.cargar();
            servicioRepository.cargar();
            refrescarTabla();
            mostrarMensaje("Datos recargados desde la base de datos.");
        } catch (PersistenciaException e) {
            AlertaUtil.error("Error de base de datos", e.getMessage());
        }
    }

    // ===================== Navegación a vistas secundarias =====================

    /** Abre el formulario de servicio. aEditar == null significa "nuevo". */
    private void abrirFormulario(Servicio aEditar) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource(RUTA_VISTAS + "ServicioForm.fxml"));
            Parent raiz = loader.load();

            // Transferencia de datos HACIA la vista secundaria
            ServicioFormController formulario = loader.getController();
            formulario.inicializar(servicioRepository, clienteRepository, aEditar);

            mostrarModal(raiz, aEditar == null ? "Nuevo servicio" : "Editar servicio " + aEditar.getCodigo());

            // Transferencia de datos DE VUELTA al controlador principal (al cerrar el modal)
            Servicio resultado = formulario.getResultado();
            if (resultado != null) {
                refrescarTabla();
                tablaServicios.getSelectionModel().select(resultado);
                mostrarMensaje("Servicio " + resultado.getCodigo()
                        + (aEditar == null ? " registrado." : " actualizado.")
                        + " Costo: " + FormatoUtil.pesos(resultado.calcularCosto()));
            }
        } catch (IOException e) {
            AlertaUtil.error("Error", "No se pudo abrir el formulario: " + e.getMessage());
        }
    }

    @FXML
    private void onClientes() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource(RUTA_VISTAS + "Clientes.fxml"));
            Parent raiz = loader.load();
            ClientesController controlador = loader.getController();
            controlador.inicializar(clienteRepository, servicioRepository);

            mostrarModal(raiz, "Gestión de clientes");

            // Si se modificaron clientes, se recargan los servicios para ver los nombres actualizados
            if (controlador.huboCambios()) {
                servicioRepository.cargar();
                refrescarTabla();
                mostrarMensaje("Clientes actualizados.");
            }
        } catch (IOException e) {
            AlertaUtil.error("Error", "No se pudo abrir la ventana de clientes: " + e.getMessage());
        } catch (PersistenciaException e) {
            AlertaUtil.error("Error de base de datos", e.getMessage());
        }
    }

    @FXML
    private void onReportes() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource(RUTA_VISTAS + "Reportes.fxml"));
            Parent raiz = loader.load();
            ReportesController controlador = loader.getController();
            controlador.inicializar(servicioRepository);
            mostrarModal(raiz, "Reportes");
        } catch (IOException e) {
            AlertaUtil.error("Error", "No se pudo abrir la ventana de reportes: " + e.getMessage());
        }
    }

    /** Muestra una ventana MODAL: bloquea la principal hasta que se cierre (showAndWait). */
    private void mostrarModal(Parent raiz, String titulo) {
        Stage ventana = new Stage();
        ventana.initOwner(tablaServicios.getScene().getWindow());
        ventana.initModality(Modality.WINDOW_MODAL);
        ventana.setTitle(titulo);
        ventana.setScene(new Scene(raiz));
        ventana.showAndWait();
    }
}
