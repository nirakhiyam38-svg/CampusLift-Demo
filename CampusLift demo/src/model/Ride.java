package model;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

/** A ride offered by a student driver. */
public class Ride {

    public enum Status { ACTIVE, CANCELLED, COMPLETED }

    private int id;
    private final String driverId;
    private String driverName;
    private String driverPhone;
    private String startLocation;
    private String destination;
    private LocalDate date;
    private LocalTime time;
    private int totalSeats;
    private int seatsAvailable;
    private double fare;
    private String notes;
    private Status status;

    public Ride(int id, String driverId, String driverName, String driverPhone,
                String startLocation, String destination, LocalDate date, LocalTime time,
                int totalSeats, int seatsAvailable, double fare, String notes, Status status) {
        this.id = id;
        this.driverId = driverId;
        this.driverName = driverName;
        this.driverPhone = driverPhone;
        this.startLocation = startLocation;
        this.destination = destination;
        this.date = date;
        this.time = time;
        this.totalSeats = totalSeats;
        this.seatsAvailable = seatsAvailable;
        this.fare = fare;
        this.notes = notes == null ? "" : notes;
        this.status = status;
    }

    public int getId() { return id; }
    public String getDriverId() { return driverId; }
    public String getDriverName() { return driverName; }
    public String getDriverPhone() { return driverPhone; }
    public String getStartLocation() { return startLocation; }
    public String getDestination() { return destination; }
    public LocalDate getDate() { return date; }
    public LocalTime getTime() { return time; }
    public int getTotalSeats() { return totalSeats; }
    public int getSeatsAvailable() { return seatsAvailable; }
    public double getFare() { return fare; }
    public String getNotes() { return notes; }
    public Status getStatus() { return status; }

    public void setId(int id) { this.id = id; }
    public void setDriverName(String driverName) { this.driverName = driverName; }
    public void setDriverPhone(String driverPhone) { this.driverPhone = driverPhone; }
    public void setStartLocation(String startLocation) { this.startLocation = startLocation; }
    public void setDestination(String destination) { this.destination = destination; }
    public void setDate(LocalDate date) { this.date = date; }
    public void setTime(LocalTime time) { this.time = time; }
    public void setTotalSeats(int totalSeats) { this.totalSeats = totalSeats; }
    public void setSeatsAvailable(int seatsAvailable) { this.seatsAvailable = seatsAvailable; }
    public void setFare(double fare) { this.fare = fare; }
    public void setNotes(String notes) { this.notes = notes == null ? "" : notes; }
    public void setStatus(Status status) { this.status = status; }

    public LocalDateTime getDepartureTime() {
        return LocalDateTime.of(date, time);
    }

    public boolean hasDeparted() {
        return getDepartureTime().isBefore(LocalDateTime.now());
    }

    public boolean isFull() {
        return seatsAvailable <= 0;
    }

    /** A ride can be requested only while it is active, not full and not yet departed. */
    public boolean isBookable() {
        return status == Status.ACTIVE && !isFull() && !hasDeparted();
    }
}
