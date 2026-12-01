package com.maidbooking.model.entity;

import com.maidbooking.model.enums.BookingStatus;
import com.maidbooking.model.enums.BookingType;
import com.maidbooking.model.enums.ServiceType;

import java.time.LocalDateTime;
import java.util.List;

public class Booking {

    private String id;
    private String customerId;
    private String maidId;
    private ServiceType serviceType;
    private BookingType bookingType;
    private BookingStatus status;
    private RecurrenceRule recurrenceRule;
    private List<BookingOccurrence> occurrences;
    private LocalDateTime createdAt;

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getCustomerId() { return customerId; }
    public void setCustomerId(String customerId) { this.customerId = customerId; }

    public String getMaidId() { return maidId; }
    public void setMaidId(String maidId) { this.maidId = maidId; }

    public ServiceType getServiceType() { return serviceType; }
    public void setServiceType(ServiceType serviceType) { this.serviceType = serviceType; }

    public BookingType getBookingType() { return bookingType; }
    public void setBookingType(BookingType bookingType) { this.bookingType = bookingType; }

    public BookingStatus getStatus() { return status; }
    public void setStatus(BookingStatus status) { this.status = status; }

    public RecurrenceRule getRecurrenceRule() { return recurrenceRule; }
    public void setRecurrenceRule(RecurrenceRule recurrenceRule) { this.recurrenceRule = recurrenceRule; }

    public List<BookingOccurrence> getOccurrences() { return occurrences; }
    public void setOccurrences(List<BookingOccurrence> occurrences) { this.occurrences = occurrences; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
