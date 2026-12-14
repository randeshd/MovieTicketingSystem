package com.movieticketing.model;

import com.movieticketing.exception.PaymentException;
import java.math.BigDecimal;

public class CardPayment extends Payment {

    private String cardLast4;
    private String cardNumber;
    private String nameOnCard;
    private String cvn;
    private boolean atCounter;

    public CardPayment(BigDecimal amount, String cardLast4, boolean atCounter) {
        super(amount);
        this.cardLast4 = cardLast4;
        this.atCounter = atCounter;
    }

    public CardPayment(BigDecimal amount, String cardNumber, String nameOnCard, String cvn) {
        super(amount);
        this.atCounter = false;
        this.cardNumber = cardNumber;
        this.nameOnCard = nameOnCard;
        this.cvn = cvn;
    }

    @Override
    public void process() throws PaymentException {
        if (!atCounter) {
            String digits = cardNumber == null ? "" : cardNumber.replace(" ", "");
            String name = nameOnCard == null ? "" : nameOnCard.trim();
            String code = cvn == null ? "" : cvn.trim();
            if (!digits.matches("\\d{16}")) {
                setStatus(PaymentStatus.FAILED);
                throw new PaymentException("Card number must be 16 digits.");
            }
            if (!name.matches("[A-Za-z][A-Za-z .'-]{1,48}")) {
                setStatus(PaymentStatus.FAILED);
                throw new PaymentException("Enter the name on the card.");
            }
            if (!code.matches("\\d{3,4}")) {
                setStatus(PaymentStatus.FAILED);
                throw new PaymentException("CVN must be 3 or 4 digits.");
            }
            this.cardNumber = digits;
            this.nameOnCard = name;
            this.cvn = code;
            this.cardLast4 = digits.substring(12);
        }
        markSuccess();
    }

    @Override
    public String getMethod() {
        return "CARD";
    }

    @Override
    public boolean isAtCounter() {
        return atCounter;
    }

    public String getCardLast4() {
        return cardLast4;
    }
}
