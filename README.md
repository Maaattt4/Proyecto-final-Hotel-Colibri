# Hotel Colibrí – Proyecto final SOA

Sistema de reservas de hotel: una API REST (Java 21, Spring Boot, MySQL) que usa dos servicios SOAP hechos en Python (divisas y pagos).

## Integrantes

- Gibran de Jesus Razo Toledo
- Jorge Alberto Mompin Gonzalez
- Genesis Mariana Aguilar Teran

## Estructura

```
soap/   servicios SOAP de divisas y pagos, y sus scripts de prueba
api/    API REST en Spring Boot
docs/   documento de arquitectura (PDF), colección de Postman, WSDL y evidencias
```

## Requisitos

- Python 3 con `venv`
- Java 21
- MySQL 8 en el puerto 3306

> spyne 2.14 no funciona con Python 3.12 o más nuevo, por eso `requirements.txt` lo instala desde GitHub (versión 2.15).

## Cómo arrancarlo

**1. Servicios SOAP** (cada uno en su terminal):

```powershell
cd soap
python -m venv .venv
.venv\Scripts\python.exe -m pip install -r requirements.txt
.venv\Scripts\python.exe divisas_service.py      # puerto 8001
.venv\Scripts\python.exe pagos_service.py        # puerto 8002
```

**2. API REST** (la base `hotel_colibri` y las habitaciones 101, 102 y 201 se crean solas):

```powershell
$env:DB_USER = "root"
$env:DB_PASSWORD = "tu_contraseña"
cd api
.\mvnw.cmd spring-boot:run
```

La API queda en `http://localhost:8080/api/v1` y su documentación en `http://localhost:8080/swagger-ui.html`.

## Cómo probarlo

- **SOAP:** con los servicios arriba, correr `probar_divisas.py` y `probar_pagos.py`.
- **API:** importar `docs/hotel-colibri.postman_collection.json` en Postman (o abrir `docs/evidencias/bruno/collection` en Bruno) y enviar las peticiones en orden. Antes de la última (caso 18) hay que apagar el servicio de divisas.

Las capturas de cada prueba están en `docs/evidencias/bruno/`.

## Responsabilidades del equipo

| Integrante | Avance 1 | Avance 2 | Entrega final |
|---|---|---|---|
| Gibran | Servicio de divisas, WSDL y script de prueba; entorno (venv, repositorio, README) | Cliente SOAP en Spring Boot y cotización de reservas | Operación de pago y reembolso al cancelar |
| Genesis | Inventario de servicios, glosario de datos y principios de SOA | Servicio de pagos y facturación y sus pruebas | Facturación, respuestas JSON-LD y documento en PDF |
| Mompin | Diagrama de arquitectura, tabla de recursos REST y secuencia del pago | Entidades JPA, MySQL, habitaciones, huéspedes y reservas | Ciclo de vida de la reserva, manejo de errores, OpenAPI y colección de Postman |

## Uso de inteligencia artificial

Usamos Claude y Gemini como apoyo para la documentación, para resolver dudas, para funciones concretas, para pedir ideas y darle forma al proyecto, y como ayuda y guía para elaborar el código.
