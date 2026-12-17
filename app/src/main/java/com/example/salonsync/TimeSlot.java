package com.example.salonsync;

/** A start time the customer can choose. */
public class TimeSlot {
    private final int start;
    private final int chairs;
    private boolean selected;

    TimeSlot(int start, int chairs) {
        this.start = start;
        this.chairs = chairs;
    }

    int getStart() { return start; }
    int getChairs() { return chairs; }
    boolean isSelected() { return selected; }
    void setSelected(boolean selected) { this.selected = selected; }
}
