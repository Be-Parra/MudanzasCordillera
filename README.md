# Mudanzas y Fletes Cordillera

Aplicación de escritorio en **Java + JavaFX** para registrar los servicios de mudanza y flete
que solicitan los clientes, revisar su estado y calcular el costo de cada uno.
Evaluación Final Transversal — DSY1102 Programación Orientada a Objetos.

## Tecnologías

| Elemento | Versión |
|---|---|
| JDK | 17 o superior |
| JavaFX (controls + fxml) | 21.0.5 (Maven) |
| MySQL Server | 8.x |
| Driver JDBC | mysql-connector-j 8.4.0 (Maven) |
| IDE | NetBeans o IntelliJ IDEA (proyecto Maven) |

## Cómo ejecutar

1. **Base de datos**: encender MySQL (Laragon o XAMPP), abrir `db/script_mudanzas_cordillera.sql` en MySQL Workbench y ejecutarlo completo.
   Crea la base `mudanzas_cordillera` con sus tablas, restricciones y datos de prueba.
2. **Credenciales**: revisar `USUARIO` y `CLAVE` en
   `src/main/java/cl/cordillera/mudanzas/conexion/ConexionBD.java` (por defecto `root` sin clave).
3. **Ejecutar**:
   - NetBeans: *File → Open Project*, seleccionar la carpeta y presionar **Run** (ejecuta `mvn clean javafx:run`).
   - IntelliJ: *File → Open*, cargar Maven y ejecutar `javafx:run` desde el panel Maven (o la clase `App`).
   La primera vez Maven descarga JavaFX y el driver.

## Arquitectura (MVC + DAO/Repository)

```
src/main/java/cl/cordillera/mudanzas/
├── App.java              Clase de inicio (Application): arma las capas y abre la vista principal
├── modelo/               Servicio (abstracta), Mudanza, Flete, Cliente, Asegurable (interfaz), enums
├── controlador/          Controladores de cada vista FXML
├── repositorio/          ClienteRepository, ServicioRepository (colección + reglas de negocio)
├── dao/                  Interfaces CrudDAO, ClienteDAO, ServicioDAO (contrato)
│   └── mysql/            Implementaciones JDBC con PreparedStatement
├── conexion/             ConexionBD (parámetros centralizados, obtener/cerrar conexión)
├── excepcion/            ValidacionException, ReglaNegocioException, PersistenciaException
└── util/                 Validaciones, formato de pesos y alertas
src/main/resources/cl/cordillera/mudanzas/vista/   Vistas FXML + estilos.css
db/                       Script SQL y MER normalizado
```

Flujo de una operación:
`Vista (FXML) → Controlador → Repository → DAO (interfaz) → DAO MySQL → Base de datos`
y de vuelta: `Repository actualiza su colección → Controlador refresca la ObservableList → TableView`.

## Reglas de negocio

- **Mudanza**: $50.000 + $20.000 por ambiente + $400 por km; embalaje +$30.000.
- **Flete**: $25.000 + $20 por kg + $300 por km; Frágil +20 %, Refrigerada +35 %.
- **Seguro** (interfaz `Asegurable`): +$10.000 en ambos tipos.
- Código `MUD-0000` / `FLE-0000`, único y no modificable.
- Estados en orden: Solicitado → Programado → En ruta → Completado (todo servicio parte en Solicitado).
- Máximo **3 servicios por cliente** y máximo **5 mudanzas y 10 fletes** que no estén Completados.

Ejemplos de la ficha (incluidos en los datos de prueba):
`MUD-0001` (3 ambientes, 20 km, con embalaje, sin seguro) = **$148.000** ·
`FLE-0001` (800 kg, 15 km, Frágil, con seguro) = **$64.600**.
