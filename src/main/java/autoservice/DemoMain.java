package autoservice;

import autoservice.config.ApplicationConfig;
import autoservice.model.Car;
import autoservice.model.Customer;
import autoservice.model.RepairOrder;
import autoservice.model.RepairStatus;
import autoservice.repository.InMemoryRepairRepository;
import autoservice.service.AppointmentService;
import autoservice.service.RepairService;

import java.nio.file.Path;
import java.time.LocalDateTime;

public class DemoMain {
    public static void main(String[] args) throws Exception {
        String configPath = System.getProperty("app.config");
        if (configPath == null || configPath.isBlank()) {
            throw new IllegalArgumentException("Передайте -Dapp.config=config/dev.properties");
        }

        ApplicationConfig config = ApplicationConfig.load(Path.of(configPath));
        System.out.printf(
                "Конфигурация загружена: %s, постов: %d, слот: %d минут%n",
                config.environment(), config.posts(), config.slotMinutes()
        );

        if (args.length > 0 && args[0].equals("--check-config")) {
            return;
        }

        String key = System.getenv("STATUS_KEY");
        if (key == null || key.isBlank()) {
            throw new IllegalStateException("Не задана переменная STATUS_KEY");
        }

        RepairService repairService = new RepairService(new InMemoryRepairRepository());
        AppointmentService appointments = new AppointmentService(
                repairService,
                config,
                LocalDateTime.of(2026, 1, 1, 9, 0),
                key
        );

        System.out.printf(
                "Слот 0: %s — %s%n",
                appointments.slotStart(0), appointments.slotEnd(0)
        );

        for (int i = 1; i <= 3; i++) {
            Customer customer = new Customer(i, "Клиент " + i, "000");
            Car car = new Car(i, "Автомобиль", "TEST" + i, customer.getId());
            try {
                RepairOrder order = appointments.book(
                        0, 100 + i, customer, car, "Стандартное обслуживание"
                );
                System.out.println("Создан заказ #" + order.getId());
                if (i == 1) {
                    appointments.changeStatus(order.getId(), RepairStatus.IN_PROGRESS, key);
                    System.out.println("Статус первого заказа изменён");
                }
            } catch (IllegalStateException exception) {
                System.out.println("Отказ: " + exception.getMessage());
            }
        }
    }
}