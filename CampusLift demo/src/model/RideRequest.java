package model;

import java.time.LocalDate;

/** A student's request to join a ride (one seat per request). */
public class RideRequest {

    public enum Status { PENDING, ACCEPTED, REJECTED, CANCELLED, COMPLETED }

    private final int id;
    private final int rideId;
    private final String riderId;
    private final String riderName;
    private final String riderPhone;
    private final LocalDate requestedOn;
    private Status status;

    public RideRequest(int id, int rideId, String riderId, String riderName,
                       String riderPhone, LocalDate requestedOn, Status status) {
        this.id = id;
        this.rideId = rideId;
        this.riderId = riderId;
        this.riderName = riderName;
        this.riderPhone = riderPhone;
        this.requestedOn = requestedOn;
        this.status = status;
    }

    public int getId() { return id; }
    public int getRideId() { return rideId; }
    public String getRiderId() { return riderId; }
    public String getRiderName() { return riderName; }
    public String getRiderPhone() { return riderPhone; }
    public LocalDate getRequestedOn() { return requestedOn; }
    public Status getStatus() { return status; }
    public void setStatus(Status status) { this.status = status; }

    /** Pending or accepted requests are the "live" ones. */
    public boolean isActive() {
        return status == Status.PENDING || status == Status.ACCEPTED;
    }
}
