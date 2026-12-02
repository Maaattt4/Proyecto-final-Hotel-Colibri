from decimal import Decimal, ROUND_HALF_UP
from wsgiref.simple_server import make_server

from spyne import Application, ServiceBase, Unicode, Array, Fault, rpc
from spyne.model.primitive import Decimal as SpyneDecimal
from spyne.protocol.soap import Soap11
from spyne.server.wsgi import WsgiApplication

# Tasas fijas del PDF: cuantos pesos (MXN) vale 1 unidad de cada moneda.
# Si luego queremos otra moneda solo se agrega aqui y ya
TASAS = {
    "MXN": Decimal("1.00"),
    "USD": Decimal("18.00"),
    "EUR": Decimal("21.00"),
    "CAD": Decimal("13.00"),
}

DOS_DECIMALES = Decimal("0.01")
SEIS_DECIMALES = Decimal("0.000001")


def validar_monedas(origen, destino):
    # Esto lo usan las dos operaciones, asi no repetimos el mismo Fault.
    # Es Client porque el que se equivoco fue el que llamo, no el servicio
    if origen not in TASAS or destino not in TASAS:
        raise Fault(
            faultcode="Client.MonedaNoSoportada",
            faultstring="Moneda no soportada: %s -> %s" % (origen, destino),
        )



class DivisasService(ServiceBase):

    @rpc(_returns=Array(Unicode))
    def listarMonedas(ctx):
        # las llaves del diccionario son los codigos (MXN, USD...)
        return list(TASAS.keys())

    @rpc(
        Unicode(min_occurs=1, nillable=False),
        Unicode(min_occurs=1, nillable=False),
        _returns=SpyneDecimal,
    )
    def obtenerTipoCambio(ctx, origen, destino):
        validar_monedas(origen, destino)

        # Cuantas unidades de destino me dan por 1 de origen.
        # Ej: MXN -> USD = 1/18 = 0.055556 (un peso es poquito dolar)
        tipo = TASAS[origen] / TASAS[destino]
        return tipo.quantize(SEIS_DECIMALES, rounding=ROUND_HALF_UP)

    @rpc(
        SpyneDecimal(min_occurs=1, nillable=False),
        Unicode(min_occurs=1, nillable=False),
        Unicode(min_occurs=1, nillable=False),
        _returns=SpyneDecimal,
    )
    def convertir(ctx, monto, origen, destino):
        validar_monedas(origen, destino)

        # por si acaso lo pasamos a Decimal de python
        monto = Decimal(monto)

        if monto <= 0:
            raise Fault(
                faultcode="Client.MontoInvalido",
                faultstring=f"El monto debe ser mayor a cero (llego {monto})",
            )

        # Ojo: primero se multiplica y se divide y hasta el final se redondea.
        # Si usaramos el tipo de cambio ya redondeado se arrastra error
        resultado = monto * TASAS[origen] / TASAS[destino]

        # ROUND_HALF_UP = "medio hacia arriba", que es lo que pide el pdf
        # (el round() normal de python NO hace eso, por eso usamos Decimal)
        return resultado.quantize(DOS_DECIMALES, rounding=ROUND_HALF_UP)


application = Application(
    [DivisasService],
    tns="http://hotelcolibri.mx/divisas",
    name="Divisas",
    in_protocol=Soap11(validator="lxml"),
    out_protocol=Soap11(),
)

wsgi_application = WsgiApplication(application)

if __name__ == "__main__":
    server = make_server("0.0.0.0", 8001, wsgi_application)
    print("Servidor escuchando en http://localhost:8001/")
    print("WSDL disponible en http://localhost:8001/?wsdl")
    server.serve_forever()
