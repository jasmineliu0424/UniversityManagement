package org.management.shipping.transport;


import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class Truck {
    private String address;

    public Truck(String address) {
        this.address = address;
    }

    // Complex method to deliver the material via Truck - DO NOT REFACTOR THIS METHOD!!!
    public void deliver() {
        // Imagine that there is a complex delivery logic via Truck here so do not change this method
        complexTruckMethod();

        System.out.println("Material is ready to delivery via " + this.getClass().getSimpleName() + " at " +
                getFormatterDate() + " at address: " + address);
    }

    private String getFormatterDate() {
        LocalDateTime date = LocalDateTime.now();
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss");

        return formatter.format(date);
    }

    private void complexTruckMethod() {
        // Imagine that there is a complex Truck-specific logic here
        System.out.println("Executing complex Truck-specific logic...");
    }
}
