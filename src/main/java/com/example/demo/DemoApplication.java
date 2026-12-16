package com.example.demo;

import io.github.cdimascio.dotenv.Dotenv;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

import java.util.concurrent.Executor;

@Slf4j
@EnableAsync
@SpringBootApplication
public class DemoApplication {

	public static void main(String[] args) {
		loadDotenvIfPresent();
		SpringApplication.run(DemoApplication.class, args);
	}

	@Bean(name = "fcmTaskExecutor")
	public Executor fcmTaskExecutor() {
		ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
		executor.setCorePoolSize(2);
		executor.setMaxPoolSize(4);
		executor.setQueueCapacity(50);
		executor.setThreadNamePrefix("fcm-async-");
		executor.initialize();
		return executor;
	}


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
