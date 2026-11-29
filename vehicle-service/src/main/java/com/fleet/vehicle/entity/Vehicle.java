package com.fleet.vehicle.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "vehicles")
public class Vehicle {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true, nullable = false)
    private String registrationNumber;

    private String model;

    private String category;

    private String status;

    private Double dailyRate;

    private Double mileage;

    private Integer fuelLevel;

    private String location;

    private java.time.LocalDate lastServiceDate;

    public Vehicle() {
    }

    public Vehicle(Long id, String registrationNumber, String model, String category, String status) {
        this.id = id;
        this.registrationNumber = registrationNumber;
        this.model = model;
        this.category = category;
        this.status = status;
    }

    public Vehicle(Long id, String registrationNumber, String model, String category, String status,
                   Double dailyRate, Double mileage, Integer fuelLevel, String location, java.time.LocalDate lastServiceDate) {
        this.id = id;
        this.registrationNumber = registrationNumber;
        this.model = model;
        this.category = category;
        this.status = status;
        this.dailyRate = dailyRate;
        this.mileage = mileage;
        this.fuelLevel = fuelLevel;
        this.location = location;
        this.lastServiceDate = lastServiceDate;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getRegistrationNumber() {
        return registrationNumber;
    }

    public void setRegistrationNumber(String registrationNumber) {
        this.registrationNumber = registrationNumber;
    }

    public String getModel() {
        return model;
    }

    public void setModel(String model) {
        this.model = model;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public Double getDailyRate() {
        return dailyRate;
    }

    public void setDailyRate(Double dailyRate) {
        this.dailyRate = dailyRate;
    }

    public Double getMileage() {
        return mileage;
    }

    public void setMileage(Double mileage) {
        this.mileage = mileage;
    }

    public Integer getFuelLevel() {
        return fuelLevel;
    }

    public void setFuelLevel(Integer fuelLevel) {
        this.fuelLevel = fuelLevel;
    }

    public String getLocation() {
        return location;
    }

    public void setLocation(String location) {
        this.location = location;
    }

    public java.time.LocalDate getLastServiceDate() {
        return lastServiceDate;
    }

    public void setLastServiceDate(java.time.LocalDate lastServiceDate) {
        this.lastServiceDate = lastServiceDate;
    }
}