package autoservice;

import autoservice.config.ApplicationConfig;
import autoservice.model.Car;
import autoservice.model.Customer;
import autoservice.model.RepairOrder;
import autoservice.model.RepairStatus;
import autoservice.repository.InMemoryRepairRepository;
import autoservice.service.AppointmentService;
import autoservice.service.RepairService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.file.Path;
import java.time.LocalDateTime;

public class DemoMain {
    private static final Logger LOGGER = LoggerFactory.getLogger(DemoMain.class);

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
                System.out.printf("Машина №%d (%s): создан заказ #%d%n", i, car.getLicensePlate(), order.getId());
                if (i == 1) {
                    demonstrateStatusAccess(appointments, order, key);
                }
            } catch (IllegalStateException exception) {
                System.out.printf("Машина №%d (%s): отказ — %s%n", i, car.getLicensePlate(), exception.getMessage());
            }
        }
    }

    private static void demonstrateStatusAccess(
            AppointmentService appointments, RepairOrder order, String key
    ) {
        expectStatusDenied(appointments, order, null, "missing key");
        expectStatusDenied(appointments, order, key + "-invalid", "incorrect key");

        appointments.changeStatus(order.getId(), RepairStatus.IN_PROGRESS, key);
        if (order.getStatus() != RepairStatus.IN_PROGRESS) {
            throw new IllegalStateException("Status was not changed after authorization");
        }
        LOGGER.info("STATUS ACCESS: Jenkins credential accepted; orderId={}, status=IN_PROGRESS", order.getId());
    }

    private static void expectStatusDenied(
            AppointmentService appointments, RepairOrder order, String suppliedKey, String scenario
    ) {
        try {
            appointments.changeStatus(order.getId(), RepairStatus.IN_PROGRESS, suppliedKey);
        } catch (SecurityException exception) {
            if (order.getStatus() != RepairStatus.NEW) {
                throw new IllegalStateException("Unauthorized request changed the order status");
            }
            LOGGER.info("STATUS ACCESS: {} rejected; orderId={}, status=NEW", scenario, order.getId());
            return;
        }
        throw new IllegalStateException("Unauthorized status change was allowed");
    }
}
