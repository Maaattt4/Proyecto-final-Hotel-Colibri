# Hotel Colibrí – Proyecto final SOA

Sistema de reservas con dos servicios SOAP (Python + spyne) y una API REST (Java 21, Spring Boot, MySQL).

## Integrantes

- Gibran de Jesus Razo Toledo
- Jorge Alberto Mompin Gonzalez
- Genesis Mariana Aguilar Teran

## Estado del proyecto

| Avance | Contenido | Estado |
|---|---|---|
| 1 · Diseño | Borrador de documento y servicio de divisas con WSDL | Hecho (`docs/borrador_arquitectura.md`, `soap/divisas_service.py`) |
| 2 · Demostración | Servicios SOAP + API con habitaciones, huéspedes, reservas, cotización, pago y facturación | Hecho (`soap/pagos_service.py`, `api/`) |
| Final | Documento en PDF, OpenAPI, colección de Postman y evidencias | Pendiente |

## Estructura

```
soap/   divisas_service.py, pagos_service.py, requirements.txt y scripts de prueba
api/    proyecto Spring Boot (WSDL en src/main/resources/wsdl)
docs/   borrador de arquitectura y copias de los WSDL
```

## Requisitos

- Python 3 con `venv` y Git (para instalar spyne desde GitHub).
- Java 21 o superior y MySQL 8 corriendo en el puerto 3306.

> El enunciado pide Python 3.11. Con Python 3.12 o posterior, `spyne 2.14` (PyPI) no se puede importar, así que `requirements.txt` instala el commit de GitHub `2.15.0a0`, el mismo que usamos en las actividades.

## Cómo crear la base de datos

La API crea la base `hotel_colibri` y sus tablas al arrancar (`createDatabaseIfNotExist` y `ddl-auto=update`) y carga las habitaciones 101, 102 y 201. Solo hay que definir las credenciales de MySQL como variables de entorno (no se guardan en el repositorio):

```powershell
$env:DB_USER = "root"
$env:DB_PASSWORD = "tu_contraseña"
```

## Cómo arrancar los tres servicios

Servicios SOAP (dos terminales distintas):

```powershell
cd soap
python -m venv .venv
.venv\Scripts\python.exe -m pip install -r requirements.txt
.venv\Scripts\python.exe divisas_service.py
```

```powershell
cd soap
.venv\Scripts\python.exe pagos_service.py
```

- Divisas: `http://localhost:8001/` · WSDL `http://localhost:8001/?wsdl`
- Pagos: `http://localhost:8002/` · WSDL `http://localhost:8002/?wsdl`

API REST (tercera terminal, con las variables de MySQL definidas):

```powershell
cd api
.\mvnw.cmd spring-boot:run
```

La API queda en `http://localhost:8080/api/v1`.

## Cómo probarlo

Servicios SOAP, con cada servicio corriendo:

```powershell
cd soap
.venv\Scripts\python.exe probar_divisas.py
.venv\Scripts\python.exe probar_pagos.py
```

API: con los tres servicios arriba, se prueba con Postman o curl. Ejemplos:

```powershell
curl http://localhost:8080/api/v1/divisas
curl http://localhost:8080/api/v1/habitaciones
curl "http://localhost:8080/api/v1/reservas/1/cotizacion?moneda=USD"
```

## Responsabilidades del equipo

| Integrante | Avance 1 | Avance 2 | Entrega final |
|---|---|---|---|
| Gibran | Servicio de divisas, WSDL y script de prueba; entorno (venv, repositorio, README) | Cliente SOAP en Spring Boot y cotización de reservas (`/api/v1/reservas/{id}/cotizacion`) | Operación de pago (composición divisas + pagos) y reembolso al cancelar |
| Genesis | Inventario de servicios, glosario de datos y principios de SOA | Servicio de pagos y facturación (`pagos_service.py`) y sus pruebas | Facturación, respuestas JSON-LD y documento en PDF |
| Mompin | Diagrama de arquitectura, tabla de recursos REST y secuencia del pago | Entidades JPA, MySQL, habitaciones, huéspedes y reservas con regla de no traslape | Ciclo de vida de la reserva, traducción de errores, OpenAPI y colección de Postman |

## Uso de inteligencia artificial

Usamos Claude y Gemini como apoyo para la documentación, para resolver dudas, para funciones concretas, para pedir ideas y darle forma al proyecto, y como ayuda y guía para elaborar el código.


