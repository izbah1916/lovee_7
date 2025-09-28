package org.ren1kron;

import java.io.Serializable;

public class Address implements Validatable, Serializable {
    private String zipCode;
    private Location town;

    public Address() {
    }

    public Address(String zipCode, Location town) {
        this.zipCode = zipCode;
        this.town = town;
    }

    @Override
    public boolean validate() {
        if (zipCode == null || zipCode.length() < 4) return false;
        if (town == null || !town.validate()) return false;
        return true;
    }

    public String getZipCode() {
        return zipCode;
    }

    public void setZipCode(String zipCode) {
        this.zipCode = zipCode;
    }

    public Location getTown() {
        return town;
    }

    public void setTown(Location town) {
        this.town = town;
    }

    @Override
    public String toString() {
        return "Address{" +
                "zipCode='" + zipCode + '\'' +
                ", town=" + town +
                '}';
    }
}
