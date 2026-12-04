# Dumbo – Spring Boot + PostgreSQL

Java 17 · Spring Boot 3 · Spring Data JPA · PostgreSQL · patrones de diseño (ver PATRONES.md).

## 1. Base de datos (pgAdmin)
1. Query Tool sobre **postgres** → ejecutar `database/01_crear_base.sql`.
2. Refrescar Databases. Query Tool sobre **dumbo**:
   - (solo si ya habías ejecutado un script antes) `database/00_limpiar_si_ya_ejecutaste_antes.sql`
   - `database/02_tablas_y_datos.sql`
3. Al final debe mostrar: mesas 12 · productos 14 · meseros 1 · administradores 1.

## 2. Conexión
Cambia `TU_PASSWORD` en `src/main/resources/application-local.properties`.

## 3. Ejecutar
Ejecuta `DumboApplication` y abre http://localhost:8080/index.html
(`/api/estado-bd` confirma que la base conecta).

| Área | Dirección | Usuario de prueba |
|---|---|---|
| Cliente | `/index.html` | se crea con «Crear cuenta» |
| Administrador | `/admin/login.html` | `admin` / `admin123` |
| Mesero | `/mesero/login.html` | `mesero` / `mesero123` |

(Cambia las claves de prueba antes de entregar: se pueden crear usuarios nuevos desde Administrador → Usuarios.)

## Cómo funciona
- **Sesión**: HTTP con contraseñas BCrypt, sin Spring Security. Rutas `/api/admin/**` solo para el administrador, `/api/mesero/**` solo para el mesero.
- **Pedir** exige haber iniciado sesión (`pedido.id_cliente` es obligatorio). En mesa se elige la mesa con su código; delivery y recojo usan `/delivery.html`. El stock se descuenta al pedir y se devuelve si se cancela.
- **Llamar al mesero** (flujo del diagrama): el cliente llama desde su mesa → llega **en vivo al administrador** (`PENDIENTE`) → el administrador pulsa **«Derivar al mesero»** (`DERIVADO`, guarda `id_admin` e `id_mesero`) → el aviso llega **en vivo al mesero**, que lo marca **«Ya la atendí»** (`ATENDIDO`).
- **Pedidos**: el administrador los avanza (Recibido → En cocina → Listo → Entregado), los cobra (suma 1 punto al cliente) o los cancela; el mesero entrega los pedidos listos de mesa. Una mesa vuelve a «Libre» cuando todo su consumo está entregado y cobrado, o desde el panel.
- **Avisos en vivo**: Server-Sent Events (`/api/avisos/stream`) conectados a `CentralAvisos` (Observer).
- **Reportes** leen las vistas `v_ventas_por_dia` y `v_productos_mas_vendidos`.

## Pantallas solo de diseño (sin tablas en la BD)
**Reservar mesa** (cliente, administrador y mesero): la BD no tiene tabla de reservas, así que queda como diseño.
Se quitaron **reclamos** y **calificar atención** por el mismo motivo. «Armar mi copa» sí funciona: se guarda como el producto «Copa Dumbo» con el precio del Decorator y la composición en `pedido.nota`.

## Pruebas
Clic derecho en `src/test/java` → Run 'All Tests'.
