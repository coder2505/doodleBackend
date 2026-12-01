package com.example.demo;

import io.github.cdimascio.dotenv.Dotenv;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@Slf4j
@SpringBootApplication
public class DemoApplication {

	public static void main(String[] args) {
		loadDotenvIfPresent();
		SpringApplication.run(DemoApplication.class, args);
	}

	/**
	 * Loads entries declared in a local .env file into JVM system properties
	 * without overriding existing system properties or OS environment variables.
	 */
	public static void loadDotenvIfPresent() {
		Dotenv dotenv = Dotenv.configure()
				.ignoreIfMissing()
				.load();

		dotenv.entries(Dotenv.Filter.DECLARED_IN_ENV_FILE).forEach(entry -> {
			String key = entry.getKey();
			if (System.getProperty(key) == null && System.getenv(key) == null) {
				System.setProperty(key, entry.getValue());
			}
		});
	}

}
