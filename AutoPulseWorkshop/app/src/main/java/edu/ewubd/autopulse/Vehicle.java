package edu.ewubd.autopulse;

public class Vehicle {
    public String id;
    public String ownerPhone;
    public String make;
    public String model;
    public String year;
    public String plateNumber;
    public String fuelType;
    public int mileage;
    public String lastServiceDate;

    public Vehicle(String id, String ownerPhone, String make, String model, String year,
                   String plateNumber, String fuelType, int mileage, String lastServiceDate) {
        this.id = id;
        this.ownerPhone = ownerPhone;
        this.make = make;
        this.model = model;
        this.year = year;
        this.plateNumber = plateNumber;
        this.fuelType = fuelType;
        this.mileage = mileage;
        this.lastServiceDate = lastServiceDate;
    }

    public String getDisplayTitle() {
        return year + " " + make + " " + model + " (" + plateNumber + ")";
    }

    @Override
    public String toString() {
        return getDisplayTitle();
    }
}
