package com.utp.homesecure.shared.infrastructure.config;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class DatabaseUrlTest {

	@Test
	void convierteLaCadenaDeNeonAFormatoJdbc() {
		var jdbc = DatabaseUrl.parse(
				"postgresql://usuario:cl%40ve+1@ep-demo-pooler.us-east-1.aws.neon.tech/neondb?sslmode=require&channel_binding=require");

		assertEquals("jdbc:postgresql://ep-demo-pooler.us-east-1.aws.neon.tech/neondb?sslmode=require&channelBinding=require",
				jdbc.url());
		assertEquals("usuario", jdbc.user());
		assertEquals("cl@ve+1", jdbc.password());
	}

	@Test
	void conservaElPuerto() {
		assertEquals("jdbc:postgresql://localhost:5433/hs", DatabaseUrl.parse("postgres://a:b@localhost:5433/hs").url());
	}

	@Test
	void rechazaUnaCadenaIncompleta() {
		assertThrows(IllegalArgumentException.class, () -> DatabaseUrl.parse("postgresql://sin-credenciales/base"));
	}
}
