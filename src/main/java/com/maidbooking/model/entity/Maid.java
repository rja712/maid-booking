package com.maidbooking.model.entity;

import com.maidbooking.model.enums.Gender;
import com.maidbooking.model.enums.ServiceType;

import java.math.BigDecimal;
import java.util.List;
import java.util.Set;

public class Maid {

    private String id;
    private String name;
    private Gender gender;
    private String locality;
    private Set<ServiceType> skills;
    private BigDecimal pricePerHour;
    private double rating;
    private List<AvailabilityWindow> availabilityWindows;

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public Gender getGender() { return gender; }
    public void setGender(Gender gender) { this.gender = gender; }

    public String getLocality() { return locality; }
    public void setLocality(String locality) { this.locality = locality; }

    public Set<ServiceType> getSkills() { return skills; }
    public void setSkills(Set<ServiceType> skills) { this.skills = skills; }

    public BigDecimal getPricePerHour() { return pricePerHour; }
    public void setPricePerHour(BigDecimal pricePerHour) { this.pricePerHour = pricePerHour; }

    public double getRating() { return rating; }
    public void setRating(double rating) { this.rating = rating; }

    public List<AvailabilityWindow> getAvailabilityWindows() { return availabilityWindows; }
    public void setAvailabilityWindows(List<AvailabilityWindow> availabilityWindows) { this.availabilityWindows = availabilityWindows; }
}
