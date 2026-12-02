package com.hotelcolibri.api.controllers;

import static com.hotelcolibri.api.Constantes.*;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import com.hotelcolibri.api.model.HabitacionModel;
import com.hotelcolibri.api.model.HuespedModel;
import com.hotelcolibri.api.model.ReservaModel;

// Convierte las entidades a JSON-LD con el vocabulario de schema.org.
// Se usan Map para poder poner llaves como "@context" y "@type"
public final class Representaciones {

    private static final String CONTEXTO = "https://schema.org";

    private Representaciones() {}

    private static String url(String ruta, Long id) {
        return ServletUriComponentsBuilder.fromCurrentContextPath()
                .path(ruta + "/{id}").buildAndExpand(id).toUriString();
    }

    public static Map<String, Object> huesped(HuespedModel h) {
        Map<String, Object> json = new LinkedHashMap<>();
        json.put("@context", CONTEXTO);
        json.put("@type", "Person");
        json.put("@id", url("/api/v1/huespedes", h.getId()));
        json.put("identifier", String.valueOf(h.getId()));
        json.put("name", h.getNombre());
        json.put("email", h.getCorreo());
        json.put("telephone", h.getTelefono());
        return json;
    }

    public static Map<String, Object> habitacion(HabitacionModel h) {
        Map<String, Object> ocupacion = new LinkedHashMap<>();
        ocupacion.put("@type", "QuantitativeValue");
        ocupacion.put("maxValue", h.getCapacidad());

        Map<String, Object> oferta = new LinkedHashMap<>();
        oferta.put("@type", "Offer");
        oferta.put("price", h.getPrecioNoche());
        oferta.put("priceCurrency", MONEDA_BASE);

        Map<String, Object> json = new LinkedHashMap<>();
        json.put("@context", CONTEXTO);
        json.put("@type", "HotelRoom");
        json.put("@id", url("/api/v1/habitaciones", h.getId()));
        json.put("identifier", h.getNumero());
        json.put("name", nombreHabitacion(h));
        json.put("occupancy", ocupacion);
        json.put("offers", oferta);
        // propiedades propias (estan en el glosario)
        json.put("tipoHabitacion", h.getTipo().name());
        json.put("activa", h.getActiva());
        return json;
    }

    public static Map<String, Object> reserva(ReservaModel r) {
        Map<String, Object> cliente = new LinkedHashMap<>();
        cliente.put("@type", "Person");
        cliente.put("name", r.getHuesped().getNombre());
        cliente.put("email", r.getHuesped().getCorreo());

        Map<String, Object> cuarto = new LinkedHashMap<>();
        cuarto.put("@type", "HotelRoom");
        cuarto.put("identifier", r.getHabitacion().getNumero());
        cuarto.put("name", nombreHabitacion(r.getHabitacion()));

        Map<String, Object> json = new LinkedHashMap<>();
        json.put("@context", CONTEXTO);
        json.put("@type", "LodgingReservation");
        json.put("@id", url("/api/v1/reservas", r.getId()));
        json.put("reservationId", PREFIJO_RESERVA + r.getId());
        json.put("reservationStatus", estadoSchema(r));
        json.put("checkinTime", r.getEntrada().toString());
        json.put("checkoutTime", r.getSalida().toString());
        json.put("numAdults", r.getNumHuespedes());
        json.put("underName", cliente);
        json.put("reservationFor", cuarto);
        json.put("totalPrice", r.getTotalMxn());
        json.put("priceCurrency", MONEDA_BASE);
        json.put("estadoHotel", r.getEstado().name());

        // propiedades propias: solo aparecen cuando ya existen
        if (r.getFolioPago() != null) {
            json.put("folioPago", r.getFolioPago());
            json.put("monedaPagada", r.getMonedaPago());
            json.put("montoPagado", r.getMontoPagado());
        }
        if (r.getFolioFactura() != null) {
            json.put("folioFactura", r.getFolioFactura());
        }
        return json;
    }

    public static Map<String, Object> cotizacion(BigDecimal monto, String moneda) {
        Map<String, Object> json = new LinkedHashMap<>();
        json.put("@context", CONTEXTO);
        json.put("@type", "PriceSpecification");
        json.put("price", monto);
        json.put("priceCurrency", moneda.trim().toUpperCase());
        return json;
    }

    private static String nombreHabitacion(HabitacionModel h) {
        return "Habitación " + h.getNumero() + " – " + h.getTipo().name();
    }

    // schema.org no tiene EN_CURSO ni FINALIZADA, por eso van como ReservationConfirmed
    // y el estado exacto viaja en la propiedad propia estadoHotel
    private static String estadoSchema(ReservaModel r) {
        return switch (r.getEstado()) {
            case PENDIENTE -> "https://schema.org/ReservationPending";
            case CANCELADA -> "https://schema.org/ReservationCancelled";
            default -> "https://schema.org/ReservationConfirmed";
        };
    }
}
