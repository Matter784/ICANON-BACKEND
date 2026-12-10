package com.icanon.backend.config;

import io.github.cdimascio.dotenv.Dotenv;
import org.springframework.context.annotation.Configuration;

@Configuration
public class EnvConfig {

    public static final Dotenv dotenv = Dotenv.configure()
            .ignoreIfMissing()
            .load();

    static {
        setIfPresent("ALLOWED_ORIGINS");
        setIfPresent("STORAGE_ACCESS_KEY");
        setIfPresent("STORAGE_SECRET_KEY");
        setIfPresent("STORAGE_REGION");
        setIfPresent("STORAGE_BUCKET");
        setIfPresent("STORAGE_ENDPOINT");
        setIfPresent("STORAGE_PUBLIC_ENDPOINT");
        setIfPresent("FRONTEND_URL");
        setIfPresent("ADMIN_URL");
    }

    private static void setIfPresent(String key) {
        String value = dotenv.get(key);
        if (value != null && !value.isBlank()) {
            System.setProperty(key, value);
        }
    }
}
