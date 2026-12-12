package cl.cordillera.mudanzas;

import cl.cordillera.mudanzas.controlador.PrincipalController;
import cl.cordillera.mudanzas.dao.ClienteDAO;
import cl.cordillera.mudanzas.dao.ServicioDAO;
import cl.cordillera.mudanzas.dao.mysql.ClienteDAOMySQL;
import cl.cordillera.mudanzas.dao.mysql.ServicioDAOMySQL;
import cl.cordillera.mudanzas.excepcion.PersistenciaException;
import cl.cordillera.mudanzas.repositorio.ClienteRepository;
import cl.cordillera.mudanzas.repositorio.ServicioRepository;
import cl.cordillera.mudanzas.util.AlertaUtil;
import java.io.IOException;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

/**
 * Clase de inicio (hereda de Application). Ciclo de vida JavaFX:
 * launch() -> start(Stage) -> se muestra la ventana principal.
 * Aquí se "arman" las capas: DAO -> Repository -> Controlador.
 */
public class App extends Application {

    @Override
    public void start(Stage stage) {
        // 1) Capa de datos: implementaciones concretas, guardadas en variables de tipo INTERFAZ
        ClienteDAO clienteDAO = new ClienteDAOMySQL();
        ServicioDAO servicioDAO = new ServicioDAOMySQL();

        // 2) Repositories: reciben el DAO por constructor (inyección de dependencias)
        ClienteRepository clienteRepository = new ClienteRepository(clienteDAO);
        ServicioRepository servicioRepository = new ServicioRepository(servicioDAO);

        try {
            clienteRepository.cargar();
            servicioRepository.cargar();

            // 3) Vista principal (FXML) y su controlador
            FXMLLoader loader = new FXMLLoader(App.class.getResource("vista/Principal.fxml"));
            Parent raiz = loader.load();
            PrincipalController controlador = loader.getController();
            controlador.setRepositorios(servicioRepository, clienteRepository);

            stage.setTitle("Mudanzas y Fletes Cordillera - Gestión de servicios");
            stage.setScene(new Scene(raiz));
            stage.setMinWidth(1080);
            stage.setMinHeight(600);
            stage.show();
        } catch (PersistenciaException e) {
            AlertaUtil.error("Sin conexión a la base de datos",
                    "No fue posible conectar con MySQL.\n\n" + e.getMessage()
                    + "\n\nRevise que el servidor esté encendido, que exista la base "
                    + "'mudanzas_cordillera' (script en carpeta db/) y el usuario/clave en ConexionBD.");
            Platform.exit();
        } catch (IOException e) {
            AlertaUtil.error("Error al cargar la vista", "No se pudo cargar Principal.fxml: " + e.getMessage());
            Platform.exit();
        }
    }

    public static void main(String[] args) {
        launch(args);
    }
}
