package com.hotelcolibri.api.services;

import static com.hotelcolibri.api.Constantes.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.hotelcolibri.api.dto.FacturaRequest;
import com.hotelcolibri.api.dto.PagoRequest;
import com.hotelcolibri.api.dto.ReservaRequest;
import com.hotelcolibri.api.exceptions.ConflictoException;
import com.hotelcolibri.api.exceptions.ErrorInternoException;
import com.hotelcolibri.api.exceptions.RecursoNoEncontradoException;
import com.hotelcolibri.api.exceptions.ReglaNegocioException;
import com.hotelcolibri.api.exceptions.SolicitudInvalidaException;
import com.hotelcolibri.api.model.EstadoReserva;
import com.hotelcolibri.api.model.HabitacionModel;
import com.hotelcolibri.api.model.HuespedModel;
import com.hotelcolibri.api.model.ReservaModel;
import com.hotelcolibri.api.repositories.IReservaRepository;
import com.hotelcolibri.api.soap.DivisasSoapClient;
import com.hotelcolibri.api.soap.PagosSoapClient;

@Service
public class ReservaService {

    private static final Logger log = LoggerFactory.getLogger(ReservaService.class);

    private final IReservaRepository reservaRepository;
    private final HabitacionService habitacionService;
    private final HuespedService huespedService;
    private final DivisasSoapClient divisas;
    private final PagosSoapClient pagos;

    public ReservaService(IReservaRepository reservaRepository,
                          HabitacionService habitacionService,
                          HuespedService huespedService,
                          DivisasSoapClient divisas,
                          PagosSoapClient pagos) {
        this.reservaRepository = reservaRepository;
        this.habitacionService = habitacionService;
        this.huespedService = huespedService;
        this.divisas = divisas;
        this.pagos = pagos;
    }

    // ---------- consultas ----------

    public ReservaModel obtener(Long id) {
        return reservaRepository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe la reserva " + id));
    }

    public List<ReservaModel> listar(EstadoReserva estado, Long huespedId) {
        return reservaRepository.filtrar(estado, huespedId);
    }

    // ---------- crear ----------

    // @Transactional para que revisar el traslape y guardar sea una sola operacion
    @Transactional
    public ReservaModel crear(ReservaRequest datos) {
        // Regla 1: salida despues de entrada y la entrada no puede estar en el pasado
        if (!datos.salida().isAfter(datos.entrada())) {
            throw new SolicitudInvalidaException(MSG_FECHAS_INVALIDAS);
        }
        if (datos.entrada().isBefore(LocalDate.now())) {
            throw new SolicitudInvalidaException("La fecha de entrada no puede estar en el pasado");
        }

        HuespedModel huesped = huespedService.obtener(datos.huespedId());
        HabitacionModel habitacion = habitacionService.obtener(datos.habitacionId());

        // Regla 5: una habitacion inactiva no se puede reservar
        if (!habitacion.getActiva()) {
            throw new ReglaNegocioException("La habitacion " + habitacion.getNumero() + " esta inactiva");
        }

        // Regla 3: no pueden ser mas huespedes que la capacidad
        if (datos.numHuespedes() > habitacion.getCapacidad()) {
            throw new ReglaNegocioException("La habitacion " + habitacion.getNumero()
                    + " tiene capacidad para " + habitacion.getCapacidad() + " huespedes");
        }

        // Regla 2: no traslape
        if (reservaRepository.existeTraslape(habitacion.getId(), datos.entrada(), datos.salida())) {
            throw new ConflictoException("La habitacion " + habitacion.getNumero() + " ya esta ocupada en esas fechas");
        }

        // Regla 4: el total lo calcula el servidor = noches x precio por noche.
        // Contamos los dias que el huesped esta en el hotel: llega el 15 y se va el 18,
        // o sea los dias 15, 16, 17 y 18
        long noches = ChronoUnit.DAYS.between(datos.entrada(), datos.salida()) + 1;
        BigDecimal total = habitacion.getPrecioNoche().multiply(BigDecimal.valueOf(noches));

        ReservaModel reserva = new ReservaModel();
        reserva.setHuesped(huesped);
        reserva.setHabitacion(habitacion);
        reserva.setEntrada(datos.entrada());
        reserva.setSalida(datos.salida());
        reserva.setNumHuespedes(datos.numHuespedes());
        reserva.setEstado(EstadoReserva.PENDIENTE);
        reserva.setTotalMxn(total);
        return reservaRepository.save(reserva);
    }

    // ---------- cotizacion ----------

    public BigDecimal cotizar(Long id, String moneda) {
        ReservaModel reserva = obtener(id);
        return convertirTotal(reserva.getTotalMxn(), moneda);
    }

    // Si ya es MXN no hace falta molestar al servicio de divisas
    private BigDecimal convertirTotal(BigDecimal totalMxn, String moneda) {
        String codigo = moneda.trim().toUpperCase();
        if (codigo.equals(MONEDA_BASE)) {
            return totalMxn;
        }
        return divisas.convertir(totalMxn, MONEDA_BASE, codigo);
    }

    // ---------- pagar (composicion de servicios) ----------

    public ReservaModel pagar(Long id, PagoRequest datos) {
        // 1) la reserva tiene que estar PENDIENTE
        ReservaModel reserva = obtener(id);
        if (reserva.getEstado() != EstadoReserva.PENDIENTE) {
            throw new ConflictoException("Solo se puede pagar una reserva PENDIENTE (esta " + reserva.getEstado() + ")");
        }

        // 2) convertir el total a la moneda elegida (Divisas)
        String moneda = datos.moneda().trim().toUpperCase();
        BigDecimal monto = convertirTotal(reserva.getTotalMxn(), moneda);

        // 3) cobrar (Pagos). Si esto falla la reserva sigue PENDIENTE porque todavia no guardamos nada
        String folio = pagos.autorizarPago(PREFIJO_RESERVA + reserva.getId(), monto, moneda, datos.tokenTarjeta());

        // 4) guardar folio, moneda y monto, y pasar a CONFIRMADA
        try {
            reserva.setFolioPago(folio);
            reserva.setMonedaPago(moneda);
            reserva.setMontoPagado(monto);
            reserva.setEstado(EstadoReserva.CONFIRMADA);
            return reservaRepository.save(reserva);
        } catch (RuntimeException e) {
            // Ya se cobro pero no se pudo guardar: compensamos devolviendo el dinero
            log.error("Fallo la BD despues de cobrar {}, se intenta reembolsar", folio, e);
            try {
                pagos.reembolsarPago(folio);
            } catch (RuntimeException ex) {
                log.error("No se pudo reembolsar {}: hay que conciliarlo a mano", folio, ex);
            }
            throw new ErrorInternoException("No se pudo registrar el pago de la reserva " + id + ", se solicito el reembolso");
        }
    }

    // ---------- facturar ----------

    public ReservaModel facturar(Long id, FacturaRequest datos) {
        ReservaModel reserva = obtener(id);

        // Regla 8: solo se factura una reserva pagada, y una sola vez
        EstadoReserva estado = reserva.getEstado();
        boolean pagada = estado == EstadoReserva.CONFIRMADA || estado == EstadoReserva.EN_CURSO
                || estado == EstadoReserva.FINALIZADA;
        if (!pagada) {
            throw new ConflictoException("Solo se puede facturar una reserva pagada (esta " + estado + ")");
        }
        if (reserva.getFolioFactura() != null) {
            throw new ConflictoException("La reserva " + id + " ya tiene la factura " + reserva.getFolioFactura());
        }

        String folioFactura = pagos.emitirFactura(reserva.getFolioPago(), datos.rfc(), datos.razonSocial());
        reserva.setFolioFactura(folioFactura);
        return reservaRepository.save(reserva);
    }

    // ---------- ciclo de vida ----------

    public ReservaModel cancelar(Long id) {
        ReservaModel reserva = obtener(id);

        if (reserva.getEstado() == EstadoReserva.PENDIENTE) {
            reserva.setEstado(EstadoReserva.CANCELADA);
        } else if (reserva.getEstado() == EstadoReserva.CONFIRMADA) {
            // Regla 9: al cancelar una reserva confirmada se reembolsa el pago.
            // Primero el reembolso: si falla, la reserva se queda CONFIRMADA
            pagos.reembolsarPago(reserva.getFolioPago());
            reserva.setEstado(EstadoReserva.CANCELADA);
        } else {
            throw new ConflictoException("No se puede cancelar una reserva " + reserva.getEstado());
        }

        return reservaRepository.save(reserva);
    }

    public ReservaModel registrarLlegada(Long id) {
        ReservaModel reserva = obtener(id);
        if (reserva.getEstado() != EstadoReserva.CONFIRMADA) {
            throw new ConflictoException("Solo se puede registrar la llegada de una reserva CONFIRMADA (esta " + reserva.getEstado() + ")");
        }
        reserva.setEstado(EstadoReserva.EN_CURSO);
        return reservaRepository.save(reserva);
    }

    public ReservaModel registrarSalida(Long id) {
        ReservaModel reserva = obtener(id);
        if (reserva.getEstado() != EstadoReserva.EN_CURSO) {
            throw new ConflictoException("Solo se puede registrar la salida de una reserva EN_CURSO (esta " + reserva.getEstado() + ")");
        }
        reserva.setEstado(EstadoReserva.FINALIZADA);
        return reservaRepository.save(reserva);
    }
}
