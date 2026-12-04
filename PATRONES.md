# Patrones de diseño – Dumbo

Todo está en `src/main/java/com/dumbo/patrones/` y es Java puro (sin base de datos ni Spring), con sus pruebas en `src/test/java/com/dumbo/patrones/`.

| Patrón | Dónde | Qué resuelve | Prueba |
|---|---|---|---|
| **Strategy** | `strategy/` | Costo de envío según el tipo de pedido (delivery Bs 8, gratis desde Bs 60; mesa y recojo sin costo) | `EstrategiaEnvioTest` (TDD 1) |
| **State** | `state/` | Estados del pedido: Recibido → En cocina → Listo → Entregado (o Cancelado). Un pedido entregado no vuelve atrás | `PedidoEstadoTest` (TDD 2) |
| **Decorator** | `decorator/` | «Armar mi copa»: tamaño + sabores + toppings, cada uno suma descripción y precio | `CopaDecoratorTest` (TDD 3) |
| **Observer** | `observer/` | Llamadas y pedidos llegan al administrador y al mesero sin que el cliente los conozca | `CentralAvisosTest` |

## Cómo están conectados en la aplicación
- **Strategy** → `PedidoServicio` calcula el total con `CalculadoraTotal(EstrategiaEnvio.para(tipo))`; la pantalla de delivery consulta `/api/pedidos/cotizar`.
- **State** → `Pedido.restaurar(...)` reconstruye el estado guardado en la BD; el administrador y el mesero cambian el estado y las transiciones inválidas devuelven error.
- **Decorator** → `CopaServicio.armar(...)` arma la copa de «Armar mi copa» (`CopaBase` + `ConSabor` + `ConTopping`). Se guarda como un detalle del producto «Copa Dumbo» con el precio calculado y la composición en `pedido.nota`.
- **Observer** → `CentralAvisos` es un bean único; `AvisosHub` se suscribe y empuja los avisos en vivo (SSE) a los paneles abiertos, después de que la transacción confirma.

## Ejecutar las pruebas
En IntelliJ: clic derecho sobre `src/test/java` → **Run 'All Tests'**. O con Maven: `mvn test`.

## Commits sugeridos para TDD (Taller de Programación)
1. `test: delivery de Bs 50 cuesta Bs 58` (rojo) → 2. `feat: estrategia de envío` (verde) → 3. `refactor: ...`
Repetir el ciclo para State y Decorator, cada uno en su rama (`feature/tdd-envio`, `feature/tdd-estado-pedido`, `feature/tdd-copa`).

## Nota
Los precios de las copas y toppings siguen definidos en el código (`TamanoCopa`, `Topping`).
