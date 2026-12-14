package com.movieticketing.model;

import com.movieticketing.exception.PaymentException;
import java.math.BigDecimal;
import java.time.LocalDateTime;

public abstract class Payment {

    private int paymentId;
    private BigDecimal amount = BigDecimal.ZERO;
    private LocalDateTime paymentTime;
    private PaymentStatus status;

    protected Payment(BigDecimal amount) {
        if (amount != null && amount.compareTo(BigDecimal.ZERO) >= 0) {
            this.amount = amount;
        }
    }

    public abstract void process() throws PaymentException;

    public abstract String getMethod();

    public abstract boolean isAtCounter();

    protected void markSuccess() {
        this.status = PaymentStatus.SUCCESS;
        this.paymentTime = LocalDateTime.now();
    }

    public int getPaymentId() {
        return paymentId;
    }

    public void setPaymentId(int paymentId) {
        if (paymentId > 0) {
            this.paymentId = paymentId;
        }
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public void setAmount(BigDecimal amount) {
        if (amount != null && amount.compareTo(BigDecimal.ZERO) > 0) {
            this.amount = amount;
        }
    }

    public LocalDateTime getPaymentTime() {
        return paymentTime;
    }

    public void setPaymentTime(LocalDateTime paymentTime) {
        this.paymentTime = paymentTime;
    }

    public PaymentStatus getStatus() {
        return status;
    }

    public void setStatus(PaymentStatus status) {
        this.status = status;
    }
}
