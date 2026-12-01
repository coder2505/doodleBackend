package com.example.demo.Configurations;

import com.google.auth.oauth2.GoogleCredentials;
import com.google.firebase.FirebaseApp;
import com.google.firebase.FirebaseOptions;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.ClassPathResource;

import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;

@Slf4j
@Configuration
public class FirebaseConfig {

    public static final String DEFAULT_SECRETS_PATH = "/etc/secrets/doodleapp-firebase.json";
    public static final String DEFAULT_CLASSPATH_FILE = "doodleapp-firebase.json";

    private final String secretsConfigPath;
    private final String classpathConfigFile;

    @Autowired
    public FirebaseConfig(
            @Value("${firebase.secrets.path:" + DEFAULT_SECRETS_PATH + "}") String secretsConfigPath,
            @Value("${firebase.config.file:" + DEFAULT_CLASSPATH_FILE + "}") String classpathConfigFile) {
        this.secretsConfigPath = secretsConfigPath;
        this.classpathConfigFile = classpathConfigFile;
    }

    public FirebaseConfig() {
        this(DEFAULT_SECRETS_PATH, DEFAULT_CLASSPATH_FILE);
    }

    /**
     * Opens the Firebase config stream from the secrets path if present,
     * otherwise falls back to the classpath resource.
     */
    public static InputStream openConfigStream(String secretsPath, String classpathFallback) throws IOException {
        if (secretsPath != null && !secretsPath.isBlank()) {
            Path path = Path.of(secretsPath);
            if (Files.isRegularFile(path) && Files.isReadable(path)) {
                log.debug("Loading Firebase config from {}", path);
                return Files.newInputStream(path);
            }
        }

        if (classpathFallback != null && !classpathFallback.isBlank()) {
            ClassPathResource resource = new ClassPathResource(classpathFallback);
            if (resource.exists()) {
                log.debug("Loading Firebase config from classpath resource {}", classpathFallback);
                return resource.getInputStream();
            }
        }

        throw new FileNotFoundException(
                "Firebase config file not found at " + secretsPath + " or classpath:" + classpathFallback
        );
    }

    @Bean
    FirebaseApp firebaseApp() throws IOException {
        if (FirebaseApp.getApps().isEmpty()) {
            try (InputStream serviceAccount = openConfigStream(secretsConfigPath, classpathConfigFile)) {
                FirebaseOptions options = FirebaseOptions.builder()
                        .setProjectId("doodleapp-fc91c")
                        .setCredentials(GoogleCredentials.fromStream(serviceAccount))
                        .setDatabaseUrl("https://doodleapp-fc91c-default-rtdb.firebaseio.com")
                        .build();

                return FirebaseApp.initializeApp(options);
            }
        }

        return FirebaseApp.getInstance();
    }

}
