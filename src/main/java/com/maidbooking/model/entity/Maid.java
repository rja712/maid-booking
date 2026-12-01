package com.maidbooking.model.entity;

import com.maidbooking.model.enums.Gender;
import com.maidbooking.model.enums.ServiceType;
import jakarta.persistence.*;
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
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String governmentId;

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
    @CollectionTable(name = "maid_working_hours", joinColumns = @JoinColumn(name = "maid_id"))
    private List<WorkingHours> workingHours;
}
