package cl.cordillera.mudanzas.controlador;

import cl.cordillera.mudanzas.excepcion.PersistenciaException;
import cl.cordillera.mudanzas.excepcion.ReglaNegocioException;
import cl.cordillera.mudanzas.excepcion.ValidacionException;
import cl.cordillera.mudanzas.modelo.Asegurable;
import cl.cordillera.mudanzas.modelo.Cliente;
import cl.cordillera.mudanzas.modelo.Flete;
import cl.cordillera.mudanzas.modelo.Mudanza;
import cl.cordillera.mudanzas.modelo.Servicio;
import cl.cordillera.mudanzas.modelo.TipoCarga;
import cl.cordillera.mudanzas.repositorio.ClienteRepository;
import cl.cordillera.mudanzas.repositorio.ServicioRepository;
import cl.cordillera.mudanzas.util.AlertaUtil;
import cl.cordillera.mudanzas.util.FormatoUtil;
import cl.cordillera.mudanzas.util.ValidadorUtil;
import java.util.HashMap;
import java.util.Map;
import javafx.fxml.FXML;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Control;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.stage.Stage;

/**
 * CONTROLADOR del formulario (vista secundaria ServicioForm.fxml).
 * Sirve para registrar y para editar. Valida los datos ANTES de crear el objeto.
 */
public class ServicioFormController {

    private static final String MUDANZA = "Mudanza";
    private static final String FLETE = "Flete";
    // Cliente temporal solo para calcular el costo estimado antes de elegir cliente (no se guarda)
    private static final Cliente CLIENTE_VISTA_PREVIA = new Cliente("0-0", "Vista previa", "900000000");

    @FXML private Label lblTitulo;
    @FXML private Label lblEstado;
    @FXML private Label lblCosto;
    @FXML private Label lblError;
    @FXML private ComboBox<String> cmbTipo;
    @FXML private TextField txtCodigo;
    @FXML private ComboBox<Cliente> cmbCliente;
    @FXML private TextField txtDistancia;
    @FXML private CheckBox chkSeguro;
    @FXML private GridPane panelMudanza;
    @FXML private TextField txtAmbientes;
    @FXML private CheckBox chkEmbalaje;
    @FXML private GridPane panelFlete;
    @FXML private TextField txtPeso;
    @FXML private ComboBox<TipoCarga> cmbTipoCarga;

    private ServicioRepository servicioRepository;
    private Servicio servicioEditado;   // null = modo "nuevo"
    private Servicio resultado;         // lo que se devuelve al controlador principal

    // Relaciona el nombre del campo (que viene en ValidacionException) con su control en pantalla
    private final Map<String, Control> camposPorNombre = new HashMap<>();

    @FXML
    private void initialize() {
        cmbTipo.getItems().addAll(MUDANZA, FLETE);
        cmbTipoCarga.getItems().addAll(TipoCarga.values());
        cmbTipoCarga.setValue(TipoCarga.GENERAL);

        // Un panel oculto no ocupa espacio
        panelMudanza.managedProperty().bind(panelMudanza.visibleProperty());
        panelFlete.managedProperty().bind(panelFlete.visibleProperty());

        camposPorNombre.put("Código", txtCodigo);
        camposPorNombre.put("Cliente", cmbCliente);
        camposPorNombre.put("Distancia (km)", txtDistancia);
        camposPorNombre.put("Ambientes", txtAmbientes);
        camposPorNombre.put("Peso (kg)", txtPeso);
        camposPorNombre.put("Tipo de carga", cmbTipoCarga);

        // Al cambiar el tipo se muestra el panel correspondiente
        cmbTipo.valueProperty().addListener((obs, anterior, nuevo) -> cambiarTipo(nuevo));

        // El costo estimado se recalcula en vivo con cada cambio
        txtDistancia.textProperty().addListener((obs, a, n) -> actualizarCostoEstimado());
        txtAmbientes.textProperty().addListener((obs, a, n) -> actualizarCostoEstimado());
        txtPeso.textProperty().addListener((obs, a, n) -> actualizarCostoEstimado());
        chkSeguro.selectedProperty().addListener((obs, a, n) -> actualizarCostoEstimado());
        chkEmbalaje.selectedProperty().addListener((obs, a, n) -> actualizarCostoEstimado());
        cmbTipoCarga.valueProperty().addListener((obs, a, n) -> actualizarCostoEstimado());
    }

    /**
     * Recibe los datos desde el controlador principal.
     * @param aEditar servicio a editar, o null para registrar uno nuevo
     */
    public void inicializar(ServicioRepository servicioRepository, ClienteRepository clienteRepository,
                            Servicio aEditar) {
        this.servicioRepository = servicioRepository;
        this.servicioEditado = aEditar;
        cmbCliente.getItems().setAll(clienteRepository.listar());

        if (aEditar == null) {
            lblTitulo.setText("Registrar nuevo servicio");
            lblEstado.setText("Solicitado (estado inicial)");
            cmbTipo.setValue(MUDANZA); // dispara cambiarTipo() y sugiere el código
        } else {
            cargarDatos(aEditar);
        }
    }

    /** Copia los datos del objeto a los controles (modo edición). */
    private void cargarDatos(Servicio servicio) {
        lblTitulo.setText("Editar servicio " + servicio.getCodigo());
        lblEstado.setText(servicio.getEstado().getNombre());
        cmbTipo.setValue(servicio.getTipo());
        cmbTipo.setDisable(true);     // el tipo no se cambia
        txtCodigo.setText(servicio.getCodigo());
        txtCodigo.setDisable(true);   // el código no se modifica después de registrado (C5)
        cmbCliente.setValue(servicio.getCliente());
        txtDistancia.setText(String.valueOf(servicio.getDistanciaKm()));

        if (servicio instanceof Mudanza) {
            Mudanza m = (Mudanza) servicio;
            txtAmbientes.setText(String.valueOf(m.getCantidadAmbientes()));
            chkEmbalaje.setSelected(m.isIncluyeEmbalaje());
        } else if (servicio instanceof Flete) {
            Flete f = (Flete) servicio;
            txtPeso.setText(String.valueOf(f.getPesoKg()));
            cmbTipoCarga.setValue(f.getTipoCarga());
        }
        if (servicio instanceof Asegurable) {
            chkSeguro.setSelected(((Asegurable) servicio).isConSeguro());
        }
    }

    private void cambiarTipo(String tipo) {
        boolean esMudanza = MUDANZA.equals(tipo);
        panelMudanza.setVisible(esMudanza);
        panelFlete.setVisible(!esMudanza);
        if (servicioEditado == null && servicioRepository != null) {
            String prefijo = esMudanza ? Mudanza.PREFIJO : Flete.PREFIJO;
            txtCodigo.setText(servicioRepository.generarSiguienteCodigo(prefijo));
        }
        limpiarErrores();
        actualizarCostoEstimado();
    }

    // ===================== Construcción y validación =====================

    /** Valida TODO el formulario y construye el objeto. Lanza ValidacionException al primer error. */
    private Servicio construirServicio() throws ValidacionException {
        String tipo = ValidadorUtil.seleccion(cmbTipo.getValue(), "Tipo");
        String prefijo = MUDANZA.equals(tipo) ? Mudanza.PREFIJO : Flete.PREFIJO;
        String codigo = ValidadorUtil.codigo(txtCodigo.getText(), prefijo);
        Cliente cliente = ValidadorUtil.seleccion(cmbCliente.getValue(), "Cliente");
        return crearServicio(codigo, cliente);
    }

    /** Crea una Mudanza o un Flete según el tipo elegido (el resultado se maneja como Servicio). */
    private Servicio crearServicio(String codigo, Cliente cliente) throws ValidacionException {
        int distancia = ValidadorUtil.entero(txtDistancia.getText(), "Distancia (km)",
                Servicio.DISTANCIA_MIN, Servicio.DISTANCIA_MAX);

        if (MUDANZA.equals(cmbTipo.getValue())) {
            int ambientes = ValidadorUtil.entero(txtAmbientes.getText(), "Ambientes",
                    Mudanza.AMBIENTES_MIN, Mudanza.AMBIENTES_MAX);
            return new Mudanza(codigo, cliente, distancia, ambientes,
                    chkEmbalaje.isSelected(), chkSeguro.isSelected());
        }
        int peso = ValidadorUtil.entero(txtPeso.getText(), "Peso (kg)", Flete.PESO_MIN, Flete.PESO_MAX);
        TipoCarga carga = ValidadorUtil.seleccion(cmbTipoCarga.getValue(), "Tipo de carga");
        return new Flete(codigo, cliente, distancia, peso, carga, chkSeguro.isSelected());
    }

    /** Muestra el costo en vivo usando calcularCosto() del objeto (polimorfismo). */
    private void actualizarCostoEstimado() {
        try {
            String codigoTemporal = MUDANZA.equals(cmbTipo.getValue()) ? "MUD-0000" : "FLE-0000";
            Cliente cliente = cmbCliente.getValue() != null ? cmbCliente.getValue() : CLIENTE_VISTA_PREVIA;
            Servicio temporal = crearServicio(codigoTemporal, cliente);
            lblCosto.setText(FormatoUtil.pesos(temporal.calcularCosto()));
        } catch (ValidacionException e) {
            lblCosto.setText("Complete los datos");
        }
    }

    // ===================== Eventos =====================

    @FXML
    private void onGuardar() {
        limpiarErrores();
        try {
            Servicio servicio = construirServicio();
            if (servicioEditado == null) {
                servicioRepository.registrar(servicio);
            } else {
                servicioRepository.actualizar(servicio);
            }
            resultado = servicio;   // queda disponible para el controlador principal
            cerrarVentana();
        } catch (ValidacionException e) {          // dato mal ingresado: se marca el campo
            marcarError(e.getCampo(), e.getMessage());
        } catch (ReglaNegocioException e) {        // R2, R3, código repetido
            lblError.setText(e.getMessage());
            AlertaUtil.advertencia("Regla de negocio", e.getMessage());
        } catch (PersistenciaException e) {        // problema con la base de datos
            lblError.setText(e.getMessage());
            AlertaUtil.error("Error de base de datos", e.getMessage());
        }
    }

    @FXML
    private void onCancelar() {
        resultado = null;
        cerrarVentana();
    }

    /** Getter usado por el controlador principal para recibir el resultado. */
    public Servicio getResultado() {
        return resultado;
    }

    // ===================== Apoyo visual =====================

    private void marcarError(String campo, String mensaje) {
        lblError.setText(mensaje);
        Control control = camposPorNombre.get(campo);
        if (control != null) {
            control.getStyleClass().add("campo-error");
            control.requestFocus();
        }
    }

    private void limpiarErrores() {
        lblError.setText("");
        for (Control control : camposPorNombre.values()) {
            control.getStyleClass().removeAll("campo-error");
        }
    }

    private void cerrarVentana() {
        Stage ventana = (Stage) lblTitulo.getScene().getWindow();
        ventana.close();
    }
}
