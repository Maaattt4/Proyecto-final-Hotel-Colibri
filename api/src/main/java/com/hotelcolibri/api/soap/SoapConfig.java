package com.hotelcolibri.api.soap;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.oxm.jaxb.Jaxb2Marshaller;

@Configuration
public class SoapConfig {

    // Un solo marshaller que conoce las clases generadas de los dos WSDL
    // (los paquetes se separan con dos puntos)
    @Bean
    public Jaxb2Marshaller marshaller() {
        Jaxb2Marshaller marshaller = new Jaxb2Marshaller();
        marshaller.setContextPath("mx.hotelcolibri.divisas.wsdl:mx.hotelcolibri.pagos.wsdl");
        return marshaller;
    }

    @Bean
    public DivisasSoapClient divisasSoapClient(Jaxb2Marshaller marshaller,
                                               @Value("${divisas.soap.url}") String url) {
        DivisasSoapClient client = new DivisasSoapClient();
        client.setDefaultUri(url);
        client.setMarshaller(marshaller);
        client.setUnmarshaller(marshaller);
        return client;
    }


    @Bean
    public PagosSoapClient pagosSoapClient(Jaxb2Marshaller marshaller,
                                           @Value("${pagos.soap.url}") String url) {
        PagosSoapClient client = new PagosSoapClient();
        client.setDefaultUri(url);
        client.setMarshaller(marshaller);
        client.setUnmarshaller(marshaller);
        return client;
    }
}
