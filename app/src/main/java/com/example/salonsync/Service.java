package com.example.salonsync;

public class Service {
    private String name;
    private int duration; // minutes
    private int price;
    private boolean isSelected;

    public Service(String name, int duration, int price) {
        this.name = name;
        this.duration = duration;
        this.price = price;
        this.isSelected = false;
    }

    public String getName() { return name; }
    public int getDuration() { return duration; }
    public int getPrice() { return price; }
    public boolean isSelected() { return isSelected; }
    public void setSelected(boolean selected) { isSelected = selected; }
}