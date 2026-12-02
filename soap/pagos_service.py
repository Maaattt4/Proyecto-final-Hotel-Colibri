import re
from decimal import Decimal
from wsgiref.simple_server import make_server

from spyne import Application, ServiceBase, Unicode, Boolean, Fault, rpc
from spyne.model.primitive import Decimal as SpyneDecimal
from spyne.protocol.soap import Soap11
from spyne.server.wsgi import WsgiApplication

MONEDAS = ["MXN", "USD", "EUR", "CAD"]

# Tokens de prueba (como una pasarela real en modo de pruebas, nada de numeros de tarjeta)
TOKEN_APROBADO = "tok_aprobada"
TOKENS_RECHAZADOS = ["tok_fondos_insuficientes", "tok_rechazada"]

# RFC: 3 o 4 letras, 6 digitos y 3 caracteres alfanumericos
RFC_REGEX = re.compile(r"^[A-ZÑ&]{3,4}[0-9]{6}[A-Z0-9]{3}$")

# Todo se guarda en memoria, si se apaga el servicio se pierde (el pdf dice que asi esta bien)
pagos = {}        # folio -> datos del pago
facturas = {}     # folio de pago -> folio de factura
contadores = {"pago": 0, "factura": 0}


def _siguiente_folio(tipo, prefijo):
    contadores[tipo] += 1
    # rellenamos con ceros: PAG-000001
    return "%s-%06d" % (prefijo, contadores[tipo])


def _buscar_pago(folio):
    if folio not in pagos:
        raise Fault(
            faultcode="Client.PagoInexistente",
            faultstring="No existe el pago %s" % folio,
        )
    return pagos[folio]


class PagosService(ServiceBase):

    @rpc(
        Unicode(min_occurs=1, nillable=False),
        SpyneDecimal(min_occurs=1, nillable=False),
        Unicode(min_occurs=1, nillable=False),
        Unicode(min_occurs=1, nillable=False),
        _returns=Unicode,
    )
    def autorizarPago(ctx, referencia, monto, moneda, tokenTarjeta):
        # El orden de las validaciones es el mismo que la tabla del pdf
        if Decimal(monto) <= 0:
            raise Fault(
                faultcode="Client.MontoInvalido",
                faultstring="El monto debe ser mayor a cero",
            )

        if moneda not in MONEDAS:
            raise Fault(
                faultcode="Client.MonedaNoSoportada",
                faultstring="Moneda no soportada: %s" % moneda,
            )

        if tokenTarjeta != TOKEN_APROBADO and tokenTarjeta not in TOKENS_RECHAZADOS:
            raise Fault(
                faultcode="Client.TokenInvalido",
                faultstring="Token de tarjeta invalido",
            )

        if tokenTarjeta in TOKENS_RECHAZADOS:
            raise Fault(
                faultcode="Client.PagoRechazado",
                faultstring="El banco rechazo el pago (%s)" % tokenTarjeta,
            )

        # Una referencia (RES-15) no puede tener dos pagos, si ya hay uno con esa
        # referencia entonces es duplicado y se rechaza
        for pago in pagos.values():
            if pago["referencia"] == referencia:
                raise Fault(
                    faultcode="Client.PagoDuplicado",
                    faultstring="La referencia %s ya tiene un pago" % referencia,
                )

        folio = _siguiente_folio("pago", "PAG")
        pagos[folio] = {
            "referencia": referencia,
            "monto": Decimal(monto),
            "moneda": moneda,
            "estado": "APROBADO",
        }
        return folio

    @rpc(Unicode(min_occurs=1, nillable=False), _returns=Unicode)
    def consultarPago(ctx, folioPago):
        return _buscar_pago(folioPago)["estado"]

    @rpc(Unicode(min_occurs=1, nillable=False), _returns=Boolean)
    def reembolsarPago(ctx, folioPago):
        pago = _buscar_pago(folioPago)

        if pago["estado"] == "REEMBOLSADO":
            raise Fault(
                faultcode="Client.PagoYaReembolsado",
                faultstring="El pago %s ya fue reembolsado" % folioPago,
            )

        pago["estado"] = "REEMBOLSADO"
        return True


    @rpc(
        Unicode(min_occurs=1, nillable=False),
        Unicode(min_occurs=1, nillable=False),
        Unicode(min_occurs=1, nillable=False),
        _returns=Unicode,
    )
    def emitirFactura(ctx, folioPago, rfc, razonSocial):
        pago = _buscar_pago(folioPago)

        # solo se facturan pagos APROBADOS
        if pago["estado"] != "APROBADO":
            raise Fault(
                faultcode="Client.PagoNoFacturable",
                faultstring="El pago %s esta %s y no se puede facturar" % (folioPago, pago["estado"]),
            )

        if not RFC_REGEX.match(rfc):
            raise Fault(
                faultcode="Client.RfcInvalido",
                faultstring="RFC invalido: %s" % rfc,
            )

        # cada pago admite una sola factura
        if folioPago in facturas:
            raise Fault(
                faultcode="Client.FacturaDuplicada",
                faultstring="El pago %s ya tiene la factura %s" % (folioPago, facturas[folioPago]),
            )

        folio = _siguiente_folio("factura", "FAC")
        facturas[folioPago] = folio
        return folio


application = Application(
    [PagosService],
    tns="http://hotelcolibri.mx/pagos",
    name="Pagos",
    in_protocol=Soap11(validator="lxml"),
    out_protocol=Soap11(),
)

wsgi_application = WsgiApplication(application)

if __name__ == "__main__":
    server = make_server("0.0.0.0", 8002, wsgi_application)
    print("Servidor de pagos escuchando en http://localhost:8002/")
    print("WSDL disponible en http://localhost:8002/?wsdl")
    server.serve_forever()
