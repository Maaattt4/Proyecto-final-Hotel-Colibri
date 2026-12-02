package com.hotelcolibri.api.exceptions;

import static com.hotelcolibri.api.Constantes.*;

import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;
import org.springframework.ws.client.WebServiceClientException;
import org.springframework.ws.soap.client.SoapFaultClientException;

// Aqui se traduce todo error a un ProblemDetail (formato de Spring) sin trazas.
// Extiende ResponseEntityExceptionHandler para que los errores normales de Spring MVC
// (JSON mal escrito, falta un parametro, 404 de URL...) tambien salgan como ProblemDetail
@RestControllerAdvice
public class ErrorHandler extends ResponseEntityExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(ErrorHandler.class);

    private ResponseEntity<Object> problema(HttpStatus status, String titulo, String detalle) {
        ProblemDetail pd = ProblemDetail.forStatusAndDetail(status, detalle);
        pd.setTitle(titulo);
        return ResponseEntity.status(status).body(pd);
    }

    @ExceptionHandler(RecursoNoEncontradoException.class)
    public ResponseEntity<Object> noEncontrado(RecursoNoEncontradoException e) {
        return problema(HttpStatus.NOT_FOUND, TITULO_NO_ENCONTRADO, e.getMessage());
    }

    @ExceptionHandler(SolicitudInvalidaException.class)
    public ResponseEntity<Object> invalida(SolicitudInvalidaException e) {
        return problema(HttpStatus.BAD_REQUEST, TITULO_DATOS_INVALIDOS, e.getMessage());
    }

    @ExceptionHandler({ConflictoException.class, DataIntegrityViolationException.class})
    public ResponseEntity<Object> conflicto(RuntimeException e) {
        // Si viene de la BD (por ejemplo un unique) no mostramos el mensaje interno
        String detalle = (e instanceof ConflictoException) ? e.getMessage() : "El dato ya existe o rompe una restriccion";
        return problema(HttpStatus.CONFLICT, TITULO_CONFLICTO, detalle);
    }

    @ExceptionHandler(ReglaNegocioException.class)
    public ResponseEntity<Object> regla(ReglaNegocioException e) {
        return problema(HttpStatus.UNPROCESSABLE_ENTITY, TITULO_REGLA_NEGOCIO, e.getMessage());
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<Object> tipoIncorrecto(MethodArgumentTypeMismatchException e) {
        return problema(HttpStatus.BAD_REQUEST, TITULO_DATOS_INVALIDOS, "El parametro '" + e.getName() + "' tiene un valor invalido");
    }

    @ExceptionHandler(ErrorInternoException.class)
    public ResponseEntity<Object> interno(ErrorInternoException e) {
        return problema(HttpStatus.INTERNAL_SERVER_ERROR, TITULO_ERROR_INTERNO, e.getMessage());
    }

    // Fault de un servicio SOAP: se traduce segun su codigo (tabla 6.5 del enunciado)
    @ExceptionHandler(SoapFaultClientException.class)
    public ResponseEntity<Object> soapFault(SoapFaultClientException e) {
        String codigo = e.getFaultCode() != null ? e.getFaultCode().getLocalPart() : "";
        log.warn("Fault SOAP: {} - {}", codigo, e.getFaultStringOrReason());

        if (codigo.endsWith(FAULT_MONEDA_NO_SOPORTADA)) {
            return problema(HttpStatus.BAD_REQUEST, "Moneda no soportada", "La moneda indicada no esta disponible");
        }
        if (codigo.endsWith(FAULT_RFC_INVALIDO)) {
            return problema(HttpStatus.BAD_REQUEST, "RFC invalido", "El RFC no tiene un formato valido");
        }
        if (codigo.endsWith(FAULT_MONTO_INVALIDO)) {
            return problema(HttpStatus.BAD_REQUEST, "Monto invalido", "El monto debe ser mayor a cero");
        }
        if (codigo.endsWith(FAULT_PAGO_RECHAZADO)) {
            return problema(HttpStatus.UNPROCESSABLE_ENTITY, "Pago rechazado", "El pago fue rechazado");
        }
        if (codigo.endsWith(FAULT_TOKEN_INVALIDO)) {
            return problema(HttpStatus.UNPROCESSABLE_ENTITY, "Tarjeta invalida", "El token de la tarjeta no es valido");
        }
        if (codigo.endsWith(FAULT_PAGO_DUPLICADO)) {
            return problema(HttpStatus.CONFLICT, "Pago duplicado", "Esta reserva ya tiene un pago");
        }
        if (codigo.endsWith(FAULT_FACTURA_DUPLICADA)) {
            return problema(HttpStatus.CONFLICT, "Factura duplicada", "Este pago ya tiene una factura");
        }
        // cualquier otro Fault no lo esperabamos
        return problema(HttpStatus.BAD_GATEWAY, TITULO_SERVICIO_EXTERNO, "Un servicio externo respondio con un error inesperado");
    }

    // Servicio apagado, sin respuesta o con un error HTTP que no es un Fault
    @ExceptionHandler(WebServiceClientException.class)
    public ResponseEntity<Object> servicioCaido(WebServiceClientException e) {
        log.error("Servicio SOAP no disponible: {}", e.getMessage());
        return problema(HttpStatus.SERVICE_UNAVAILABLE, TITULO_SERVICIO_NO_DISPONIBLE, "Un servicio externo no esta disponible por el momento, intenta mas tarde");
    }

    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(MethodArgumentNotValidException ex,
            HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        List<String> errores = ex.getBindingResult().getFieldErrors().stream()
                .map(f -> f.getField() + ": " + f.getDefaultMessage())
                .toList();
        ProblemDetail pd = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, "Hay datos invalidos o faltantes");
        pd.setTitle(TITULO_DATOS_INVALIDOS);
        pd.setProperty("errores", errores);
        return ResponseEntity.badRequest().body(pd);
    }

    // Lo ultimo: cualquier cosa que no esperabamos sale como 500 sin traza
    @ExceptionHandler(Exception.class)
    public ResponseEntity<Object> inesperado(Exception e) {
        log.error("Error inesperado", e);
        return problema(HttpStatus.INTERNAL_SERVER_ERROR, TITULO_ERROR_INTERNO, "Ocurrio un error inesperado");
    }
}
