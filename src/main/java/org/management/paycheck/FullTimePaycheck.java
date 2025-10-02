package org.management.paycheck;

public class FullTimePaycheck extends Paycheck {
    private final double annualSalary;

    public FullTimePaycheck(final double annualSalary, final String payableTo) {
        this.annualSalary = annualSalary;
        this.payableTo = payableTo;

        calculateTotalPay();
    }

    /**
     * Calculates the gross amount for a bi-weekly paycheck.
     * <p>
     * The value {@code 26} is used because a calendar year has 52 weeks,
     * and a bi-weekly pay schedule issues one paycheck every two weeks.
     * Therefore:
     * <pre>
     *     52 weeks ÷ 2 weeks per paycheck = 26 pay periods per year
     * </pre>
     * Dividing the {@code annualSalary} by 26 yields the gross pay amount
     * for each bi-weekly paycheck.
     */
    @Override
    protected void calculateTotalPay() {
        this.payableAmount = annualSalary / 26.0;
    }
}

