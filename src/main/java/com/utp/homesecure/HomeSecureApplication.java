package com.utp.homesecure;

import com.utp.homesecure.shared.infrastructure.config.DatabaseUrl;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class HomeSecureApplication {

	public static void main(String[] args) {
		DatabaseUrl.apply(System.getenv("DATABASE_URL"));
		SpringApplication.run(HomeSecureApplication.class, args);
	}

}
