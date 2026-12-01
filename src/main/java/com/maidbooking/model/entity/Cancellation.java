package com.maidbooking.model.entity;

import com.maidbooking.model.enums.CancellationScope;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class Cancellation {

    private String id;
    private String bookingId;
    private String occurrenceId;
    private CancellationScope scope;
    private BigDecimal refundAmount;
    private String reason;
    private LocalDateTime cancelledAt;

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getBookingId() { return bookingId; }
    public void setBookingId(String bookingId) { this.bookingId = bookingId; }

    public String getOccurrenceId() { return occurrenceId; }
    public void setOccurrenceId(String occurrenceId) { this.occurrenceId = occurrenceId; }

    public CancellationScope getScope() { return scope; }
    public void setScope(CancellationScope scope) { this.scope = scope; }

    public BigDecimal getRefundAmount() { return refundAmount; }
    public void setRefundAmount(BigDecimal refundAmount) { this.refundAmount = refundAmount; }

    public String getReason() { return reason; }
    public void setReason(String reason) { this.reason = reason; }

    public LocalDateTime getCancelledAt() { return cancelledAt; }
    public void setCancelledAt(LocalDateTime cancelledAt) { this.cancelledAt = cancelledAt; }
}
