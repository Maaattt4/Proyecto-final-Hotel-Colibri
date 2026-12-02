package com.hotelcolibri.api.soap;

import java.math.BigDecimal;

import org.springframework.ws.client.core.support.WebServiceGatewaySupport;
import org.springframework.ws.soap.client.core.SoapActionCallback;

import jakarta.xml.bind.JAXBElement;
import mx.hotelcolibri.pagos.wsdl.*;

public class PagosSoapClient extends WebServiceGatewaySupport {

    private final ObjectFactory factory = new ObjectFactory();

    public String autorizarPago(String referencia, BigDecimal monto, String moneda, String tokenTarjeta) {
        AutorizarPago req = new AutorizarPago();
        req.setReferencia(referencia);
        req.setMonto(monto);
        req.setMoneda(moneda);
        req.setTokenTarjeta(tokenTarjeta);
        AutorizarPagoResponse res = call(factory.createAutorizarPago(req), "autorizarPago");
        return res.getAutorizarPagoResult();
    }

    public String consultarPago(String folioPago) {
        ConsultarPago req = new ConsultarPago();
        req.setFolioPago(folioPago);
        ConsultarPagoResponse res = call(factory.createConsultarPago(req), "consultarPago");
        return res.getConsultarPagoResult();
    }

    public boolean reembolsarPago(String folioPago) {
        ReembolsarPago req = new ReembolsarPago();
        req.setFolioPago(folioPago);
        ReembolsarPagoResponse res = call(factory.createReembolsarPago(req), "reembolsarPago");
        return Boolean.TRUE.equals(res.isReembolsarPagoResult());
    }

    public String emitirFactura(String folioPago, String rfc, String razonSocial) {
        EmitirFactura req = new EmitirFactura();
        req.setFolioPago(folioPago);
        req.setRfc(rfc);
        req.setRazonSocial(razonSocial);
        EmitirFacturaResponse res = call(factory.createEmitirFactura(req), "emitirFactura");
        return res.getEmitirFacturaResult();
    }

    @SuppressWarnings("unchecked")
    private <T> T call(JAXBElement<?> request, String soapAction) {
        JAXBElement<T> response = (JAXBElement<T>) getWebServiceTemplate()
                .marshalSendAndReceive(request, new SoapActionCallback(soapAction));
        return response.getValue();
    }
}
