/**
 * Descriptor de módulo: declara qué módulos usa la aplicación
 * y qué paquetes abre/exporta al framework JavaFX.
 */
module cl.cordillera.mudanzas {
    requires javafx.controls;     // controles: TableView, Button, ComboBox, PieChart...
    requires javafx.fxml;         // carga de vistas .fxml
    requires java.sql;            // API JDBC (Connection, PreparedStatement, ResultSet)
    requires mysql.connector.j;   // driver JDBC de MySQL (módulo automático del .jar)

    // FXMLLoader crea los controladores e inyecta los @FXML por reflexión
    opens cl.cordillera.mudanzas.controlador to javafx.fxml;

    // JavaFX necesita acceder a la clase de inicio App
    exports cl.cordillera.mudanzas;
}
