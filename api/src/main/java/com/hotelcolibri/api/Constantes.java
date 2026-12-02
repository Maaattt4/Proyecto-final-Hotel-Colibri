package com.hotelcolibri.api;

public final class Constantes {

    private Constantes() {}

    public static final String MONEDA_BASE = "MXN";
    public static final String PREFIJO_RESERVA = "RES-";

    public static final String TITULO_NO_ENCONTRADO = "Recurso no encontrado";
    public static final String TITULO_DATOS_INVALIDOS = "Datos invalidos";
    public static final String TITULO_CONFLICTO = "Conflicto";
    public static final String TITULO_REGLA_NEGOCIO = "Regla de negocio incumplida";
    public static final String TITULO_ERROR_INTERNO = "Error interno";
    public static final String TITULO_SERVICIO_EXTERNO = "Error en un servicio externo";
    public static final String TITULO_SERVICIO_NO_DISPONIBLE = "Servicio no disponible";

    public static final String FAULT_MONEDA_NO_SOPORTADA = "MonedaNoSoportada";
    public static final String FAULT_RFC_INVALIDO = "RfcInvalido";
    public static final String FAULT_MONTO_INVALIDO = "MontoInvalido";
    public static final String FAULT_PAGO_RECHAZADO = "PagoRechazado";
    public static final String FAULT_TOKEN_INVALIDO = "TokenInvalido";
    public static final String FAULT_PAGO_DUPLICADO = "PagoDuplicado";
    public static final String FAULT_FACTURA_DUPLICADA = "FacturaDuplicada";

    public static final String MSG_FECHAS_INVALIDAS = "La fecha de salida debe ser posterior a la de entrada";
    public static final String MSG_CORREO_DUPLICADO = "Ya hay un huesped con el correo ";
    public static final String MSG_NUMERO_DUPLICADO = "Ya existe una habitacion con el numero ";
}
