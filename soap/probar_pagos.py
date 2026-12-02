from decimal import Decimal

from zeep import Client
from zeep.exceptions import Fault

# Igual que probar_divisas.py pero para el servicio de pagos (puerto 8002)
client = Client("http://localhost:8002/?wsdl")


def intentar(titulo, funcion, *args):
    # Llama a la operacion y imprime el resultado o el codigo del Fault
    try:
        r = funcion(*args)
        print("%s = %s" % (titulo, r))
        return r
    except Fault as e:
        print("%s -> Fault %s" % (titulo, e.code))


print("--- autorizarPago ---")
folio = intentar("pago RES-1 aprobado", client.service.autorizarPago, "RES-1", Decimal("300.00"), "USD", "tok_aprobada")
intentar("pago RES-1 otra vez (duplicado)", client.service.autorizarPago, "RES-1", Decimal("300.00"), "USD", "tok_aprobada")
intentar("pago RES-2 fondos insuficientes", client.service.autorizarPago, "RES-2", Decimal("100"), "MXN", "tok_fondos_insuficientes")
intentar("pago RES-3 token raro", client.service.autorizarPago, "RES-3", Decimal("100"), "MXN", "hola")
intentar("pago RES-4 moneda JPY", client.service.autorizarPago, "RES-4", Decimal("100"), "JPY", "tok_aprobada")
intentar("pago RES-5 monto 0", client.service.autorizarPago, "RES-5", Decimal("0"), "MXN", "tok_aprobada")

print("\n--- consultarPago ---")
intentar("consultarPago(%s)" % folio, client.service.consultarPago, folio)
intentar("consultarPago(PAG-999999)", client.service.consultarPago, "PAG-999999")

print("\n--- emitirFactura ---")
intentar("factura RFC valido", client.service.emitirFactura, folio, "XAXX010101000", "Publico en general")
intentar("factura otra vez", client.service.emitirFactura, folio, "XAXX010101000", "Publico en general")

folio2 = intentar("pago RES-6 aprobado", client.service.autorizarPago, "RES-6", Decimal("500"), "MXN", "tok_aprobada")
intentar("factura RFC malo", client.service.emitirFactura, folio2, "123", "Alguien")

print("\n--- reembolsarPago ---")
intentar("reembolsarPago(%s)" % folio, client.service.reembolsarPago, folio)
intentar("reembolsarPago otra vez", client.service.reembolsarPago, folio)
intentar("consultarPago despues del reembolso", client.service.consultarPago, folio)
intentar("factura de un pago reembolsado", client.service.emitirFactura, folio, "XAXX010101000", "Publico en general")
intentar("reembolsarPago(PAG-999999)", client.service.reembolsarPago, "PAG-999999")
