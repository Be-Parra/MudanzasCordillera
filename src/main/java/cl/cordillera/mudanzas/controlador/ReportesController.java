package cl.cordillera.mudanzas.controlador;

import cl.cordillera.mudanzas.modelo.EstadoServicio;
import cl.cordillera.mudanzas.modelo.Servicio;
import cl.cordillera.mudanzas.repositorio.ServicioRepository;
import cl.cordillera.mudanzas.util.FormatoUtil;
import java.util.Map;
import javafx.fxml.FXML;
import javafx.scene.chart.PieChart;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.stage.Stage;

/**
 * CONTROLADOR de Reportes.fxml. Muestra los datos agrupados que entrega
 * el Repository (colecciones Map recorridas con for-each).
 */
public class ReportesController {

    @FXML private PieChart graficoEstados;
    @FXML private Label lblTotalServicios;
    @FXML private Label lblIngresoTotal;
    @FXML private Label lblMudanzas;
    @FXML private Label lblFletes;
    @FXML private Label lblMayorCosto;
    @FXML private ListView<String> lstEstados;
    @FXML private ListView<String> lstClientes;

    public void inicializar(ServicioRepository repositorio) {
        // Servicios por estado (LinkedHashMap en el orden del enum)
        Map<EstadoServicio, Integer> porEstado = repositorio.contarPorEstado();
        for (Map.Entry<EstadoServicio, Integer> entrada : porEstado.entrySet()) {
            lstEstados.getItems().add(entrada.getKey().getNombre() + ": " + entrada.getValue());
            if (entrada.getValue() > 0) {
                graficoEstados.getData().add(new PieChart.Data(
                        entrada.getKey().getNombre() + " (" + entrada.getValue() + ")", entrada.getValue()));
            }
        }

        // Cantidad y monto por tipo
        Map<String, Integer> cantidades = repositorio.cantidadPorTipo();
        Map<String, Integer> montos = repositorio.totalPorTipo();
        lblMudanzas.setText(cantidades.getOrDefault("Mudanza", 0) + " servicios  |  "
                + FormatoUtil.pesos(montos.getOrDefault("Mudanza", 0)));
        lblFletes.setText(cantidades.getOrDefault("Flete", 0) + " servicios  |  "
                + FormatoUtil.pesos(montos.getOrDefault("Flete", 0)));

        lblTotalServicios.setText(String.valueOf(repositorio.listar().size()));
        lblIngresoTotal.setText(FormatoUtil.pesos(repositorio.calcularIngresoTotal()));

        Servicio mayor = repositorio.servicioDeMayorCosto();
        if (mayor != null) {
            lblMayorCosto.setText(mayor.getCodigo() + " (" + mayor.getTipo() + ", "
                    + mayor.getCliente().getNombreCompleto() + ")  |  " + FormatoUtil.pesos(mayor.calcularCosto()));
        } else {
            lblMayorCosto.setText("Sin servicios registrados");
        }

        // Monto por cliente (TreeMap: orden alfabético)
        for (Map.Entry<String, Integer> entrada : repositorio.totalPorCliente().entrySet()) {
            lstClientes.getItems().add(entrada.getKey() + "  ->  " + FormatoUtil.pesos(entrada.getValue()));
        }
    }

    @FXML
    private void onCerrar() {
        ((Stage) graficoEstados.getScene().getWindow()).close();
    }
}
