package org.management.paycheck;


public abstract class Paycheck {
    public String payableTo;

    protected double payableAmount;

    public double getPayableAmount() {
        return payableAmount;
    }

    public String getPayableTo() {
        return payableTo;
    }

    public void setPayableAmount(double payableAmount) {
        this.payableAmount = payableAmount;
    }

    protected abstract void calculateTotalPay();
}
