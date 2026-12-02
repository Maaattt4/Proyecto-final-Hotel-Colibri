package com.hotelcolibri.api;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

// Usa el perfil h2 para que la prueba no necesite MySQL ni los servicios SOAP encendidos
@SpringBootTest
@ActiveProfiles("h2")
class ApiApplicationTests {

	@Test
	void contextLoads() {
	}

}
