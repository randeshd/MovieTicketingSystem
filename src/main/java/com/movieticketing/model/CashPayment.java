package com.movieticketing.model;

import com.movieticketing.exception.PaymentException;
import java.math.BigDecimal;
import java.math.RoundingMode;

public class CashPayment extends Payment {

    private BigDecimal amountReceived;
    private BigDecimal changeGiven;

    public CashPayment(BigDecimal amount, BigDecimal amountReceived) {
        super(amount);
        this.amountReceived = amountReceived;
    }

    @Override
    public void process() throws PaymentException {
        if (amountReceived.compareTo(getAmount()) < 0) {
            setStatus(PaymentStatus.FAILED);
            throw new PaymentException(String.format("Not enough cash. Total is Rs. %.2f", getAmount()));
        }
        changeGiven = amountReceived.subtract(getAmount()).setScale(2, RoundingMode.HALF_UP);
        markSuccess();
    }

    @Override
    public String getMethod() {
        return "CASH";
    }

    @Override
    public boolean isAtCounter() {
        return true;
    }

    public BigDecimal getAmountReceived() {
        return amountReceived;
    }

    public BigDecimal getChangeGiven() {
        return changeGiven;
    }

    public void setChangeGiven(BigDecimal changeGiven) {
        if (changeGiven != null && changeGiven.compareTo(BigDecimal.ZERO) >= 0) {
            this.changeGiven = changeGiven;
        }
    }
}
