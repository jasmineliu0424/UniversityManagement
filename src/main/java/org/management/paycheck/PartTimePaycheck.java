package org.management.paycheck;

import java.util.concurrent.ThreadLocalRandom;

public class PartTimePaycheck extends Paycheck {
    private final double hourlyRate;

    public PartTimePaycheck(final double hourlyRate, final String payableTo) {
        this.hourlyRate = hourlyRate;
        this.payableTo = payableTo;

        calculateTotalPay();
    }

    @Override
    protected void calculateTotalPay() {
        // Simulate hours work of a part-time employee and give it bonus if hours exceed half the maximum hours
        int hoursWorked = ThreadLocalRandom.current().nextInt(0, 80 + 1);

        if (hoursWorked > 80 / 2) {
            this.payableAmount = hourlyRate * hoursWorked;
        }


    }
}
