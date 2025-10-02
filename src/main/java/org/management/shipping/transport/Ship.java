package org.management.shipping.transport;


import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class Ship {
    String address;

    public Ship(String address) {
        this.address = address;
    }

    // Complex method to deliver the material via Ship - DO NOT REFACTOR THIS METHOD!!!
    public void deliver() {
        // Imagine that there is a complex delivery logic via Ship here so do not change this method
        complexShipMethod();

        System.out.println("Material is ready to delivery via " + this.getClass().getSimpleName() + " at " +
                getFormatterDate() + " at address: " + address);
    }

    private String getFormatterDate() {
        LocalDateTime date = LocalDateTime.now();
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss");

        return formatter.format(date);
    }

    private void complexShipMethod() {
        // Imagine that there is a complex Ship-specific logic here
        System.out.println("Executing complex Ship-specific logic...");
    }
}
