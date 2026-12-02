# Hotel Colibrí – Documento de arquitectura y diseño (BORRADOR · Avance 2)

> Estado: borrador para retroalimentación. Las secciones marcadas con **(pendiente)** se completan en la entrega final (OpenAPI, decisiones y lecciones).

## 1. Descripción del sistema y diagrama de arquitectura

El Hotel Colibrí ofrece sus habitaciones en línea. La plataforma nueva es una **API REST** (fachada) que guarda los datos del hotel en MySQL y, cuando lo necesita, consume dos **servicios SOAP heredados** a partir de sus WSDL: divisas y pagos/facturación. Cada servicio corre en su propio proceso y puerto. El cliente (Postman o una web) solo habla con la API REST.

```mermaid
flowchart LR
    C["Cliente<br/>(Postman / web)"] -- "HTTP + JSON<br/>:8080 /api/v1" --> API["API REST Hotel Colibrí<br/>Spring Boot · Java 21"]
    API -- "JDBC :3306" --> DB[("MySQL<br/>hotel_colibri")]
    API -- "SOAP 1.1 / XML<br/>:8001" --> DIV["Servicio de divisas<br/>Python + spyne"]
    API -- "SOAP 1.1 / XML<br/>:8002" --> PAG["Servicio de pagos y facturación<br/>Python + spyne"]
```

| Componente | Tecnología | Puerto | Protocolo |
|---|---|---|---|
| API REST del hotel | Java 21, Spring Boot | 8080 | HTTP / JSON (JSON-LD con schema.org) |
| Base de datos | MySQL | 3306 | JDBC |
| Servicio de divisas | Python, spyne | 8001 | SOAP 1.1 |
| Servicio de pagos y facturación | Python, spyne | 8002 | SOAP 1.1 |

## 2. Inventario de servicios

| Servicio | Tipo | Responsabilidad | Operaciones / recursos | Lo consume | Contrato |
|---|---|---|---|---|---|
| Divisas | SOAP | Convertir importes entre MXN y otras monedas con tasas fijas | `listarMonedas`, `obtenerTipoCambio`, `convertir` | API REST | `http://localhost:8001/?wsdl` · copia en `docs/wsdl/divisas.wsdl` |
| Pagos y facturación | SOAP | Autorizar y reembolsar pagos con token de prueba; emitir facturas | `autorizarPago`, `consultarPago`, `reembolsarPago`, `emitirFactura` | API REST | `http://localhost:8002/?wsdl` · copia en `docs/wsdl/pagos.wsdl` |
| API del hotel | REST | Gestionar habitaciones, huéspedes y reservas; componer los servicios SOAP | Ver sección 3.3 | Clientes (Postman, web, móvil) | OpenAPI (springdoc) **(pendiente)** |

**Granularidad:** divisas y pagos son servicios separados porque cambian por razones distintas (tasas de cambio vs. pasarela de pago) y porque el de divisas se puede reutilizar sin cobrar nada (una simple cotización). La API es la única que conoce ambos.

## 3. Contratos

### 3.1 Servicio SOAP de divisas (implementado)

Espacio de nombres `http://hotelcolibri.mx/divisas` · servicio `Divisas` · clase `DivisasService` · archivo `soap/divisas_service.py`.

| Operación | Entradas | Salida | Faults |
|---|---|---|---|
| `listarMonedas` | – | `Array(Unicode)` | – |
| `obtenerTipoCambio` | `origen`, `destino` (xs:string) | xs:decimal, 6 decimales (unidades de destino por 1 de origen) | `Client.MonedaNoSoportada` |
| `convertir` | `monto` (xs:decimal), `origen`, `destino` | xs:decimal, 2 decimales | `Client.MonedaNoSoportada`, `Client.MontoInvalido` |

Tasas fijas (MXN por unidad): MXN 1.00 · USD 18.00 · EUR 21.00 · CAD 13.00.
Regla: `monto × tasa(origen) ÷ tasa(destino)`, redondeo medio hacia arriba a 2 decimales (`Decimal` con `ROUND_HALF_UP`). Tipo de cambio: `obtenerTipoCambio(MXN, USD)` = 1 ÷ 18 = 0.055556 y `obtenerTipoCambio(USD, MXN)` = 18.000000. Ejemplo: 5,400 MXN → 300.00 USD · 257.14 EUR · 415.38 CAD.
El dinero va en `xs:decimal` (no `float`, que acumula error de redondeo) y los Faults llevan el prefijo `Client.` porque el error lo cometió quien llamó, como fija el contrato del enunciado.
Todos los parámetros de entrada son obligatorios en el WSDL (`minOccurs=1`) y el servicio valida con `Soap11(validator="lxml")`.

### 3.2 Servicio SOAP de pagos y facturación (implementado)

Espacio de nombres `http://hotelcolibri.mx/pagos` · servicio `Pagos` · clase `PagosService` · archivo `soap/pagos_service.py` · puerto 8002. Los datos viven en memoria (diccionarios de Python).

| Operación | Entradas | Salida | Faults |
|---|---|---|---|
| `autorizarPago` | `referencia`, `monto` (xs:decimal), `moneda`, `tokenTarjeta` | Folio `PAG-000001` | `Client.MontoInvalido`, `Client.MonedaNoSoportada`, `Client.TokenInvalido`, `Client.PagoRechazado`, `Client.PagoDuplicado` |
| `consultarPago` | `folioPago` | `APROBADO` o `REEMBOLSADO` | `Client.PagoInexistente` |
| `reembolsarPago` | `folioPago` | `true` (xs:boolean) | `Client.PagoInexistente`, `Client.PagoYaReembolsado` |
| `emitirFactura` | `folioPago`, `rfc`, `razonSocial` | Folio `FAC-000001` | `Client.PagoInexistente`, `Client.PagoNoFacturable`, `Client.RfcInvalido`, `Client.FacturaDuplicada` |

Tokens de prueba: `tok_aprobada` aprueba; `tok_fondos_insuficientes` y `tok_rechazada` dan `PagoRechazado`; cualquier otro da `TokenInvalido`. Una referencia (por ejemplo `RES-15`) no puede tener dos pagos: si ya existe un pago con esa referencia, se rechaza como `PagoDuplicado`. Solo se facturan pagos `APROBADO` y cada pago admite una sola factura. RFC válido: 3 o 4 letras, 6 dígitos y 3 caracteres alfanuméricos (`XAXX010101000` para pruebas).

### 3.3 API REST: tabla de recursos (propuesta)

Prefijo común: `/api/v1`. Los verbos van en el método HTTP, no en la URI; las acciones del ciclo de vida son sub-recursos (sustantivos).

| # | Método | URI | Cuerpo | Respuesta | Códigos |
|---|---|---|---|---|---|
| 1 | GET | `/habitaciones` | – | Lista de habitaciones | 200 |
| 1 | POST | `/habitaciones` | número, tipo, capacidad, precioNoche | Habitación creada + `Location` | 201, 400, 409 |
| 1 | GET | `/habitaciones/{id}` | – | Habitación | 200, 404 |
| 1 | PUT | `/habitaciones/{id}` | datos de la habitación | Habitación actualizada | 200, 400, 404 |
| 1 | DELETE | `/habitaciones/{id}` | – | Desactiva la habitación (no la borra) | 204, 404 |
| 2 | GET | `/habitaciones?entrada=&salida=&huespedes=` | – | Habitaciones disponibles en el rango | 200, 400 |
| 3 | GET | `/huespedes`, `/huespedes/{id}` | – | Huéspedes | 200, 404 |
| 3 | POST | `/huespedes` | nombre, correo, teléfono | Huésped + `Location` | 201, 400, 409 |
| 3 | PUT | `/huespedes/{id}` | datos del huésped | Huésped actualizado | 200, 400, 404 |
| 4 | POST | `/reservas` | huespedId, habitacionId, entrada, salida, numHuespedes | Reserva PENDIENTE + `Location` | 201, 400, 404, 409, 422 |
| 4 | GET | `/reservas/{id}` | – | Reserva | 200, 404 |
| 5 | GET | `/reservas?estado=&huespedId=` | – | Lista filtrada | 200 |
| 6 | GET | `/api/v1/divisas` *(fija)* | – | Monedas disponibles | 200, 503 |
| 7 | GET | `/api/v1/reservas/{id}/cotizacion?moneda=USD` *(fija)* | – | Cotización | 200, 400, 404, 503 |
| 8 | POST | `/reservas/{id}/pago` | moneda, tokenTarjeta | Reserva CONFIRMADA + folio | 200, 404, 409, 422, 400, 502, 503 |
| 9 | POST | `/reservas/{id}/factura` | rfc, razonSocial | Folio de factura | 200/201, 400, 404, 409, 503 |
| 10 | POST | `/reservas/{id}/cancelacion` | – | Reserva CANCELADA | 200, 404, 409, 503 |
| 10 | POST | `/reservas/{id}/llegada` | – | Reserva EN_CURSO | 200, 404, 409 |
| 10 | POST | `/reservas/{id}/salida` | – | Reserva FINALIZADA | 200, 404, 409 |

El cliente **nunca** envía precios: el total (`noches × precio por noche`) lo calcula el servidor.

Traducción de errores (ProblemDetail, sin trazas): datos inválidos 400 · inexistente 404 · traslape o transición inválida 409 · capacidad excedida o habitación inactiva 422 · `MonedaNoSoportada`/`RfcInvalido` 400 · `PagoRechazado`/`TokenInvalido` 422 · `PagoDuplicado`/`FacturaDuplicada` 409 · otro Fault 502 · servicio SOAP caído 503.

### 3.4 Reglas de negocio (análisis del equipo)

| # | Regla del enunciado | Cómo la entendimos y aplicamos |
|---|---|---|
| 1 | Salida posterior a la entrada; la entrada no puede estar en el pasado | 400 si `salida <= entrada` o `entrada < hoy` |
| 2 | No traslape entre reservas activas de una habitación | Dos reservas se cruzan si **comparten algún día**, incluido el día de salida: se compara con `entrada <= salida_otra` y `salida >= entrada_otra`. Las canceladas no cuentan. Es la misma consulta para crear y para la disponibilidad |
| 3 | Huéspedes ≤ capacidad | 422 si `numHuespedes > capacidad` |
| 4 | Total = noches × precio, calculado por el servidor | Las noches son los **días que el huésped está en el hotel**, contando el de llegada y el de salida: `días entre entrada y salida + 1`. Del 15 al 18 de enero son 4 días |
| 5 | Habitación inactiva no se reserva; con reservas no se borra | `DELETE` desactiva la habitación (204); reservar una inactiva da 422 |
| 6 | Estado solo cambia según el ciclo de vida | Cualquier otra transición da 409 |
| 7 | Se paga en la moneda elegida, el monto sale de Divisas | Si la moneda es MXN no se llama a Divisas; si no, `convertir(total, MXN, moneda)` |
| 8 | Solo se factura una reserva pagada, una vez | Estados CONFIRMADA, EN_CURSO o FINALIZADA y sin folio de factura previo; si no, 409 |
| 9 | Cancelar una confirmada reembolsa el pago | Primero `reembolsarPago`; si falla, la reserva sigue CONFIRMADA |

## 4. Composición: pagar una reserva **(borrador)**

```mermaid
sequenceDiagram
    participant C as Cliente
    participant A as API REST
    participant D as Divisas (SOAP)
    participant P as Pagos (SOAP)
    participant B as MySQL
    C->>A: POST /reservas/{id}/pago {moneda, tokenTarjeta}
    A->>B: leer reserva
    B-->>A: reserva (debe estar PENDIENTE)
    alt moneda distinta de MXN
        A->>D: convertir(total, MXN, moneda)
        D-->>A: monto en la moneda elegida
    end
    A->>P: autorizarPago(RES-{id}, monto, moneda, token)
    P-->>A: folio PAG-xxxxxx
    A->>B: guardar folio, moneda, monto y estado CONFIRMADA
    A-->>C: 200 reserva CONFIRMADA
```

| Paso que falla | Efecto | Respuesta |
|---|---|---|
| Reserva no PENDIENTE | No se llama a ningún servicio | 409 |
| Divisas: moneda no soportada | La reserva sigue PENDIENTE | 400 |
| Divisas apagado | La reserva sigue PENDIENTE | 503 |
| Pagos: pago rechazado / token inválido | La reserva sigue PENDIENTE | 422 |
| Pagos: pago duplicado | La reserva sigue PENDIENTE | 409 |
| Pagos apagado | La reserva sigue PENDIENTE | 503 |
| Cobro aprobado pero falla la BD al guardar | Compensación propuesta: la API llama a `reembolsarPago` con el folio recién obtenido para no cobrar sin reserva confirmada; si el reembolso también falla se registra el folio en la bitácora para conciliarlo a mano | 500 sin trazas |

## 5. Principios de SOA **(borrador: evidencia concreta por completar)**

| Principio | Evidencia en el proyecto |
|---|---|
| Contrato estandarizado | WSDL de divisas y de pagos con operaciones, tipos y Faults fijados por el enunciado (`docs/wsdl/`). |
| Bajo acoplamiento | La API solo conoce el WSDL, no el código Python; las URLs de los servicios están en `application.properties` y los clientes se generan desde `src/main/resources/wsdl`. |
| Abstracción | El cliente de la API no sabe qué es un WSDL ni en qué puerto corre cada servicio. |
| Autonomía | Cada servicio SOAP corre en su propio proceso y puerto (8001, 8002). |
| Reutilización | `convertir` sirve para cotizar y para pagar. |
| Ausencia de estado | El servicio de divisas no guarda nada entre llamadas; la API REST no usa sesión. |
| Descubribilidad | `?wsdl` publicado en cada servicio y OpenAPI en la API **(pendiente)**. |
| Composición | Pagar compone Divisas + Pagos + BD (sección 4). |

## 6. Glosario de datos

| Concepto del hotel | Tipo de schema.org | Propiedades |
|---|---|---|
| Reserva | `LodgingReservation` | `reservationId`, `reservationStatus`, `checkinTime`, `checkoutTime`, `underName`, `reservationFor`, `totalPrice`, `priceCurrency`, `numAdults` + propia `estadoHotel` |
| Habitación | `HotelRoom` | `identifier`, `name`, `occupancy` (`QuantitativeValue` con `maxValue`), `offers` (`Offer` con `price` y `priceCurrency`) |
| Huésped | `Person` | `identifier`, `name`, `email`, `telephone` |
| Cotización | `PriceSpecification` | `price`, `priceCurrency` |
| Estado de la reserva | `ReservationStatusType` | ver tabla de abajo |

| `estadoHotel` | `reservationStatus` (schema.org) |
|---|---|
| PENDIENTE | `ReservationPending` |
| CONFIRMADA | `ReservationConfirmed` |
| EN_CURSO | `ReservationConfirmed` |
| FINALIZADA | `ReservationConfirmed` |
| CANCELADA | `ReservationCancelled` |

**Propiedades propias:** `estadoHotel` (string): estado exacto del ciclo de vida del hotel; existe porque schema.org no distingue entre confirmada, en curso y finalizada.

## 7. Decisiones y lecciones **(pendiente)**

Se redacta al final del proyecto.

