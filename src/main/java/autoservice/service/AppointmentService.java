package autoservice.service;

import autoservice.config.ApplicationConfig;
import autoservice.model.Car;
import autoservice.model.Customer;
import autoservice.model.RepairOrder;
import autoservice.model.RepairStatus;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

public class AppointmentService {
    private final RepairService repairService;
    private final ApplicationConfig config;
    private final LocalDateTime firstSlot;
    private final String statusKey;
    private final Map<Integer, Integer> bookingsBySlot = new HashMap<>();

    public AppointmentService(
            RepairService repairService,
            ApplicationConfig config,
            LocalDateTime firstSlot,
            String statusKey
    ) {
        this.repairService = repairService;
        this.config = config;
        this.firstSlot = firstSlot;
        this.statusKey = statusKey;
    }

    public RepairOrder book(
            int slotNumber,
            int orderId,
            Customer customer,
            Car car,
            String description
    ) {
        if (slotNumber < 0) {
            throw new IllegalArgumentException("Номер слота не может быть отрицательным");
        }

        int occupied = bookingsBySlot.getOrDefault(slotNumber, 0);
        if (occupied >= config.posts()) {
            throw new IllegalStateException(
                    "Нет свободных рабочих постов для слота " + slotNumber
            );
        }

        RepairOrder order = repairService.createOrder(orderId, customer, car, description);
        bookingsBySlot.put(slotNumber, occupied + 1);
        return order;
    }

    public LocalDateTime slotStart(int slotNumber) {
        return firstSlot.plusMinutes((long) slotNumber * config.slotMinutes());
    }

    public LocalDateTime slotEnd(int slotNumber) {
        return slotStart(slotNumber).plusMinutes(config.slotMinutes());
    }

    public void changeStatus(int orderId, RepairStatus newStatus, String suppliedKey) {
        if (statusKey == null || statusKey.isBlank()) {
            throw new IllegalStateException("Не настроен ключ смены статуса");
        }
        if (suppliedKey == null || suppliedKey.isBlank() || !statusKey.equals(suppliedKey)) {
            throw new SecurityException("Неверный ключ смены статуса");
        }
        repairService.changeStatus(orderId, newStatus);
    }
}
