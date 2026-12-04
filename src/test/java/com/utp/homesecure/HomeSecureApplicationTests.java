package com.utp.homesecure;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

// Base de datos en memoria: las pruebas no tocan los datos locales ni los de Neon.
@SpringBootTest(properties = {
		"spring.datasource.url=jdbc:h2:mem:pruebas;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
		"spring.datasource.username=sa",
		"spring.datasource.password=",
		"spring.jpa.hibernate.ddl-auto=create-drop"
})
class HomeSecureApplicationTests {

	@Test
	void contextLoads() {
	}

}
