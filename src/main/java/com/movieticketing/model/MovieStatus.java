package com.movieticketing.model;

public enum MovieStatus {
    COMING_SOON, NOW_SHOWING, ARCHIVED;

    @Override
    public String toString() {
        if (this == COMING_SOON) {
            return "Coming soon";
        }
        if (this == NOW_SHOWING) {
            return "Now showing";
        }
        return "Archived";
    }
}
