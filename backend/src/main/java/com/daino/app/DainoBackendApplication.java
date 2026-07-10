package com.daino.app;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class DainoBackendApplication {

	private static final Logger log = LoggerFactory.getLogger(DainoBackendApplication.class);

	public static void main(String[] args) {
		log.info(
				"Process env -> APP_PORT={}, DB_HOST={}, DB_PORT={}, DB_NAME={}, DB_USER={}",
				readEnv("APP_PORT", "8082"),
				readEnv("DB_HOST", "db.daino.cloud"),
				readEnv("DB_PORT", "8081"),
				readEnv("DB_NAME", "daino_db"),
				readEnv("DB_USER", "daino_app")
		);
		SpringApplication.run(DainoBackendApplication.class, args);
	}

	private static String readEnv(String name, String fallback) {
		String value = System.getenv(name);
		if(value == null || value.isBlank()) return fallback;
		return value;
	}

}
