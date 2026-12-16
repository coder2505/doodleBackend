package com.example.demo.Services;

import com.example.demo.Configurations.FirebaseConfig;
import com.google.auth.oauth2.AccessToken;
import com.google.auth.oauth2.GoogleCredentials;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.io.InputStream;
import java.util.Collections;

@Slf4j
@Service
public class FCMTokenService {

    private static final String FCM_SCOPE = "https://www.googleapis.com/auth/firebase.messaging";

    private final String secretsConfigPath;
    private final String classpathConfigFile;
    private final Object credentialsLock = new Object();
    private GoogleCredentials cachedCredentials;

    @Autowired
    public FCMTokenService(
            @Value("${firebase.secrets.path:" + FirebaseConfig.DEFAULT_SECRETS_PATH + "}") String secretsConfigPath,
            @Value("${firebase.config.file:" + FirebaseConfig.DEFAULT_CLASSPATH_FILE + "}") String classpathConfigFile) {
        this.secretsConfigPath = secretsConfigPath;
        this.classpathConfigFile = classpathConfigFile;
    }

    public FCMTokenService() {
        this(FirebaseConfig.DEFAULT_SECRETS_PATH, FirebaseConfig.DEFAULT_CLASSPATH_FILE);
    }

    public String getAccessToken() throws IOException {
        synchronized (credentialsLock) {
            if (cachedCredentials == null) {
                try (InputStream serviceAccount = FirebaseConfig.openConfigStream(secretsConfigPath, classpathConfigFile)) {
                    cachedCredentials = GoogleCredentials.fromStream(serviceAccount)
                            .createScoped(Collections.singleton(FCM_SCOPE));
                }
            }

            cachedCredentials.refreshIfExpired();

            AccessToken token = cachedCredentials.getAccessToken();
            if (token == null) {
                throw new IOException("Failed to obtain Firebase access token");
            }

            return token.getTokenValue();
        }
    }

}
