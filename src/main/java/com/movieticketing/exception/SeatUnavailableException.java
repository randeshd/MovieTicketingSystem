package com.movieticketing.exception;

public class SeatUnavailableException extends Exception {

    public SeatUnavailableException() {
        super();
    }

    public SeatUnavailableException(String message) {
        super(message);
    }
}
