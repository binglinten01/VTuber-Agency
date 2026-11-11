package com.vtuberagency.config;

import io.github.cdimascio.dotenv.Dotenv;

public class AppConfig {
    private static final Dotenv ENV = Dotenv.load();

    public static String get(String key) {
        return ENV.get(key);
    }
}
