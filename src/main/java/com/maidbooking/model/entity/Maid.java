package com.maidbooking.model.entity;

import com.maidbooking.model.enums.Gender;
import com.maidbooking.model.enums.ServiceType;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.List;
import java.util.Set;

@Entity
@Getter
@Setter
public class Maid {

    @Id
    private String id;

    private String name;

    @Enumerated(EnumType.STRING)
    private Gender gender;

    private String locality;

    private BigDecimal pricePerHour;

    private double rating;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "maid_service_type", joinColumns = @JoinColumn(name = "maid_id"))
    @Column(name = "service_type")
    @Enumerated(EnumType.STRING)
    private Set<ServiceType> serviceTypes;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "maid_availability_window", joinColumns = @JoinColumn(name = "maid_id"))
    private List<AvailabilityWindow> availabilityWindows;
}
