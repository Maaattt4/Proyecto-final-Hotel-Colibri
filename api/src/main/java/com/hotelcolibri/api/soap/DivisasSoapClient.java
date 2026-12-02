package com.hotelcolibri.api.soap;

import java.math.BigDecimal;
import java.util.List;

import org.springframework.ws.client.core.support.WebServiceGatewaySupport;
import org.springframework.ws.soap.client.core.SoapActionCallback;

import jakarta.xml.bind.JAXBElement;
import mx.hotelcolibri.divisas.wsdl.*;

public class DivisasSoapClient extends WebServiceGatewaySupport {

    private final ObjectFactory factory = new ObjectFactory();

    public List<String> listarMonedas() {
        ListarMonedas req = new ListarMonedas();
        ListarMonedasResponse res = call(factory.createListarMonedas(req), "listarMonedas");
        return res.getListarMonedasResult().getString();
    }

    public BigDecimal convertir(BigDecimal monto, String origen, String destino) {
        Convertir req = new Convertir();
        req.setMonto(monto);
        req.setOrigen(origen);
        req.setDestino(destino);
        ConvertirResponse res = call(factory.createConvertir(req), "convertir");
        return res.getConvertirResult();
    }

    // Manda el JAXBElement y regresa lo que viene adentro de la respuesta.
    // El SoapActionCallback es lo que pone la cabecera SOAPAction
    @SuppressWarnings("unchecked")
    private <T> T call(JAXBElement<?> request, String soapAction) {
        JAXBElement<T> response = (JAXBElement<T>) getWebServiceTemplate()
                .marshalSendAndReceive(request, new SoapActionCallback(soapAction));
        return response.getValue();
    }
}
