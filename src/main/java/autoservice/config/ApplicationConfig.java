package autoservice.config;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

public record ApplicationConfig(String environment, int posts, int slotMinutes) {
    public static ApplicationConfig load(Path path) throws IOException {
        if (path == null) {
            throw new IllegalArgumentException("Не задан путь к конфигурации");
        }

        Properties properties = new Properties();
        try (InputStream input = Files.newInputStream(path)) {
            properties.load(input);
        }

        String environment = required(properties, "app.environment");
        if (!environment.equals("dev") && !environment.equals("test")) {
            throw new IllegalArgumentException(
                    "Неподдерживаемое окружение: " + environment
            );
        }

        int posts = positiveInt(properties, "service.posts");
        int slotMinutes = positiveInt(properties, "service.slot.minutes");
        return new ApplicationConfig(environment, posts, slotMinutes);
    }

    private static String required(Properties properties, String name) {
        String value = properties.getProperty(name);
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Отсутствует обязательный параметр: " + name);
        }
        return value.trim();
    }

    private static int positiveInt(Properties properties, String name) {
        String value = required(properties, name);
        int number;
        try {
            number = Integer.parseInt(value);
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException("Параметр " + name + " должен быть числом", exception);
        }
        if (number <= 0) {
            throw new IllegalArgumentException("Параметр " + name + " должен быть больше нуля");
        }
        return number;
    }
}