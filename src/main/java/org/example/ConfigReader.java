package org.example;

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

public final class ConfigReader {

    private final String host;
    private final int port;

    private ConfigReader() {
        Properties properties = new Properties();

        try (InputStream input = getClass()
                .getClassLoader()
                .getResourceAsStream("application.properties")) {

            if (input != null) {
                properties.load(input);
            }

        } catch (IOException e) {
            throw new RuntimeException("Ошибка чтения конфигурации", e);
        }

        host = System.getProperty(
                "chat.host",
                properties.getProperty("server.host", "localhost")
        );

        port = Integer.parseInt(System.getProperty(
                "chat.port",
                properties.getProperty("server.port", "12345")
        ));

        if (port < 1 || port > 65535) {
            throw new IllegalArgumentException("Некорректный порт");
        }
    }

    private static class Holder {
        private static final ConfigReader INSTANCE =
                new ConfigReader();
    }

    public static ConfigReader getInstance() {
        return Holder.INSTANCE;
    }

    public String getHost() {
        return host;
    }

    public int getPort() {
        return port;
    }
}
