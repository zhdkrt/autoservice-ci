package autoservice;

import autoservice.config.ApplicationConfig;
import autoservice.model.Car;
import autoservice.model.Customer;
import autoservice.model.RepairStatus;
import autoservice.repository.InMemoryRepairRepository;
import autoservice.service.AppointmentService;
import autoservice.service.RepairService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ConfigurationTest {
    @TempDir
    Path temporaryDirectory;

    @Test
    void loadsBothProjectConfigurations() throws IOException {
        ApplicationConfig dev = ApplicationConfig.load(Path.of("config/dev.properties"));
        ApplicationConfig test = ApplicationConfig.load(Path.of("config/test.properties"));

        assertEquals(2, dev.posts());
        assertEquals(15, dev.slotMinutes());
        assertEquals(3, test.posts());
        assertEquals(30, test.slotMinutes());
    }

    @Test
    void rejectsMissingInvalidAndZeroValues() throws IOException {
        assertInvalid("app.environment=dev\nservice.slot.minutes=15\n", "service.posts");
        assertInvalid(
                "app.environment=dev\nservice.posts=abc\nservice.slot.minutes=15\n",
                "service.posts"
        );
        assertInvalid(
                "app.environment=dev\nservice.posts=0\nservice.slot.minutes=15\n",
                "service.posts"
        );
        assertInvalid(
                "app.environment=dev\nservice.posts=2\nservice.slot.minutes=-1\n",
                "service.slot.minutes"
        );
        assertInvalid(
                "app.environment=prod\nservice.posts=2\nservice.slot.minutes=15\n",
                "окружение"
        );
        assertThrows(
                IOException.class,
                () -> ApplicationConfig.load(temporaryDirectory.resolve("missing.properties"))
        );
    }

    @Test
    void capacityDurationAndStatusKeyAffectBehavior() {
        ApplicationConfig config = new ApplicationConfig("dev", 1, 15);
        String key = UUID.randomUUID().toString();
        RepairService repairs = new RepairService(new InMemoryRepairRepository());
        AppointmentService appointments = new AppointmentService(
                repairs,
                config,
                LocalDateTime.of(2026, 1, 1, 9, 0),
                key
        );

        Customer customer = new Customer(1, "Клиент", "000");
        Car car = new Car(1, "Toyota", "TEST", customer.getId());

        appointments.book(0, 101, customer, car, "Обслуживание");
        assertEquals(15, java.time.Duration.between(
                appointments.slotStart(0), appointments.slotEnd(0)
        ).toMinutes());
        assertThrows(
                IllegalStateException.class,
                () -> appointments.book(0, 102, customer, car, "Ещё обслуживание")
        );
        for (String invalidKey : new String[]{null, "", " ", key + "-invalid"}) {
            assertThrows(
                    SecurityException.class,
                    () -> appointments.changeStatus(101, RepairStatus.IN_PROGRESS, invalidKey)
            );
            assertEquals(RepairStatus.NEW, repairs.findOrder(101).getStatus());
        }
        appointments.changeStatus(101, RepairStatus.IN_PROGRESS, key);
        assertEquals(RepairStatus.IN_PROGRESS, repairs.findOrder(101).getStatus());
    }

    private void assertInvalid(String content, String expectedMessage) throws IOException {
        Path file = temporaryDirectory.resolve("invalid.properties");
        Files.writeString(file, content);
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> ApplicationConfig.load(file)
        );
        assertTrue(exception.getMessage().contains(expectedMessage));
    }
}
