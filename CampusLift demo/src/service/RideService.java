package service;

import model.Ride;
import model.RideRequest;
import model.User;
import storage.FileManager;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/**
 * The "brain" of CampusLift. It keeps users, rides and requests in memory,
 * applies the rules (seats, status changes) and saves to the text files after every change.
 *
 * Methods that change data return null on success, or an error message to show the user.
 */
public class RideService {

    private static final String SAVE_ERROR =
            "Could not save your changes to the data files. Please check the data folder.";
    private static final DateTimeFormatter STAMP = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final FileManager fileManager;
    private final List<User> users;
    private final List<Ride> rides;
    private final List<RideRequest> requests;
    private User currentUser;

    public RideService(FileManager fileManager) {
        this.fileManager = fileManager;
        this.users = fileManager.loadUsers();
        this.rides = fileManager.loadRides();
        this.requests = fileManager.loadRequests();

        if (users.isEmpty()) { // first run with no students: start with an empty profile
            users.add(new User("1000001", "New Student", "", "", ""));
            fileManager.saveUsers(users);
        }
        currentUser = users.get(0);
    }

    // ================================================================ users

    public User getCurrentUser() {
        return currentUser;
    }

    public List<User> getUsers() {
        return new ArrayList<>(users);
    }

    public User findUser(String studentId) {
        for (User u : users) {
            if (u.getStudentId().equalsIgnoreCase(studentId)) return u;
        }
        return null;
    }

    public void switchUser(String studentId) {
        User user = findUser(studentId);
        if (user != null) currentUser = user;
    }

    public String addUser(User user) {
        if (findUser(user.getStudentId()) != null) {
            return "A student with this ID already exists.";
        }
        users.add(user);
        return fileManager.saveUsers(users) ? null : SAVE_ERROR;
    }

    public String updateCurrentUser(String name, String department, String phone, String email) {
        currentUser.setName(name);
        currentUser.setDepartment(department);
        currentUser.setPhone(phone);
        currentUser.setEmail(email);
        return fileManager.saveUsers(users) ? null : SAVE_ERROR;
    }

    // ================================================================ rides

    /** Active rides that have not departed, filtered by destination text and/or date (both optional). */
    public List<Ride> searchAvailableRides(String destination, LocalDate date) {
        String wanted = destination == null ? "" : destination.trim().toLowerCase();
        List<Ride> result = new ArrayList<>();
        for (Ride ride : rides) {
            if (ride.getStatus() != Ride.Status.ACTIVE || ride.hasDeparted()) continue;
            if (!wanted.isEmpty() && !ride.getDestination().toLowerCase().contains(wanted)) continue;
            if (date != null && !ride.getDate().equals(date)) continue;
            result.add(ride);
        }
        result.sort(Comparator.comparing(Ride::getDepartureTime));
        return result;
    }

    /** Number of rides a student could request right now. */
    public int countAvailableRides() {
        int count = 0;
        for (Ride ride : rides) {
            if (ride.isBookable()) count++;
        }
        return count;
    }

    public List<Ride> getRidesByDriver(String driverId) {
        List<Ride> result = new ArrayList<>();
        for (Ride ride : rides) {
            if (ride.getDriverId().equals(driverId)) result.add(ride);
        }
        result.sort(Comparator.comparing(Ride::getDepartureTime).reversed());
        return result;
    }

    public Ride findRide(int rideId) {
        for (Ride ride : rides) {
            if (ride.getId() == rideId) return ride;
        }
        return null;
    }

    public String createRide(Ride ride) {
        ride.setId(nextRideId());
        ride.setSeatsAvailable(ride.getTotalSeats());
        ride.setStatus(Ride.Status.ACTIVE);
        rides.add(ride);
        return fileManager.saveRides(rides) ? null : SAVE_ERROR;
    }

    /** Copies the edited details into the stored ride. Seats already accepted are kept. */
    public String updateRide(Ride edited) {
        Ride ride = findRide(edited.getId());
        if (ride == null) return "This ride no longer exists.";
        String error = checkActiveRideOfCurrentDriver(ride, "edit");
        if (error != null) return error;

        int accepted = countRequests(ride.getId(), RideRequest.Status.ACCEPTED);
        if (edited.getTotalSeats() < accepted) {
            return "You already accepted " + accepted + " passenger(s), so the ride needs at least "
                    + accepted + " seat(s).";
        }
        ride.setDriverName(edited.getDriverName());
        ride.setDriverPhone(edited.getDriverPhone());
        ride.setStartLocation(edited.getStartLocation());
        ride.setDestination(edited.getDestination());
        ride.setDate(edited.getDate());
        ride.setTime(edited.getTime());
        ride.setTotalSeats(edited.getTotalSeats());
        ride.setSeatsAvailable(edited.getTotalSeats() - accepted);
        ride.setFare(edited.getFare());
        ride.setNotes(edited.getNotes());
        return fileManager.saveRides(rides) ? null : SAVE_ERROR;
    }

    /** Cancels the ride and every live request on it. */
    public String cancelRide(int rideId) {
        Ride ride = findRide(rideId);
        if (ride == null) return "This ride no longer exists.";
        String error = checkActiveRideOfCurrentDriver(ride, "cancel");
        if (error != null) return error;

        ride.setStatus(Ride.Status.CANCELLED);
        boolean historySaved = true;
        for (RideRequest request : getRequestsForRide(rideId)) {
            if (request.isActive()) {
                request.setStatus(RideRequest.Status.CANCELLED);
                historySaved &= recordHistory(ride, request.getRiderId(), "Passenger", "Cancelled");
            }
        }
        historySaved &= recordHistory(ride, ride.getDriverId(), "Driver", "Cancelled");
        return (saveRidesAndRequests() && historySaved) ? null : SAVE_ERROR;
    }

    /** Marks the ride as completed. Accepted passengers complete it too; pending requests are cancelled. */
    public String completeRide(int rideId) {
        Ride ride = findRide(rideId);
        if (ride == null) return "This ride no longer exists.";
        String error = checkActiveRideOfCurrentDriver(ride, "complete");
        if (error != null) return error;

        ride.setStatus(Ride.Status.COMPLETED);
        boolean historySaved = true;
        for (RideRequest request : getRequestsForRide(rideId)) {
            if (request.getStatus() == RideRequest.Status.ACCEPTED) {
                request.setStatus(RideRequest.Status.COMPLETED);
                historySaved &= recordHistory(ride, request.getRiderId(), "Passenger", "Completed");
            } else if (request.getStatus() == RideRequest.Status.PENDING) {
                request.setStatus(RideRequest.Status.CANCELLED);
            }
        }
        historySaved &= recordHistory(ride, ride.getDriverId(), "Driver", "Completed");
        return (saveRidesAndRequests() && historySaved) ? null : SAVE_ERROR;
    }

    private String checkActiveRideOfCurrentDriver(Ride ride, String action) {
        if (!ride.getDriverId().equals(currentUser.getStudentId())) {
            return "Only the driver can " + action + " this ride.";
        }
        if (ride.getStatus() != Ride.Status.ACTIVE) {
            return "Only active rides can be changed. This ride is already "
                    + ride.getStatus().name().toLowerCase() + ".";
        }
        return null;
    }

    // ============================================================== requests

    /** The current student asks to join a ride. */
    public String requestToJoin(int rideId) {
        Ride ride = findRide(rideId);
        if (ride == null) return "This ride no longer exists.";
        String me = currentUser.getStudentId();

        if (currentUser.getPhone().isBlank()) {
            return "Please add your phone number in your Profile before requesting a ride.";
        }
        if (ride.getDriverId().equals(me)) return "You cannot request your own ride.";
        if (ride.getStatus() != Ride.Status.ACTIVE) return "This ride is no longer available.";
        if (ride.hasDeparted()) return "This ride has already departed.";
        if (ride.isFull()) return "This ride is full.";
        for (RideRequest r : requests) {
            if (r.getRideId() == rideId && r.getRiderId().equals(me) && r.isActive()) {
                return "You have already requested this ride.";
            }
        }
        requests.add(new RideRequest(nextRequestId(), rideId, me, currentUser.getName(),
                currentUser.getPhone(), LocalDate.now(), RideRequest.Status.PENDING));
        return fileManager.saveRequests(requests) ? null : SAVE_ERROR;
    }

    /** The driver accepts a pending request: one seat is used up. */
    public String acceptRequest(int requestId) {
        RideRequest request = findRequest(requestId);
        if (request == null) return "This request no longer exists.";
        Ride ride = findRide(request.getRideId());
        if (ride == null) return "This ride no longer exists.";
        String error = checkActiveRideOfCurrentDriver(ride, "manage requests for");
        if (error != null) return error;

        if (request.getStatus() != RideRequest.Status.PENDING) return "Only pending requests can be accepted.";
        if (ride.isFull()) return "No seats left. This ride is already full.";

        request.setStatus(RideRequest.Status.ACCEPTED);
        ride.setSeatsAvailable(ride.getSeatsAvailable() - 1);
        return saveRidesAndRequests() ? null : SAVE_ERROR;
    }

    public String rejectRequest(int requestId) {
        RideRequest request = findRequest(requestId);
        if (request == null) return "This request no longer exists.";
        Ride ride = findRide(request.getRideId());
        if (ride == null) return "This ride no longer exists.";
        String error = checkActiveRideOfCurrentDriver(ride, "manage requests for");
        if (error != null) return error;

        if (request.getStatus() != RideRequest.Status.PENDING) return "Only pending requests can be rejected.";
        request.setStatus(RideRequest.Status.REJECTED);
        return fileManager.saveRequests(requests) ? null : SAVE_ERROR;
    }

    /** The passenger cancels their own pending or accepted request. An accepted seat is given back. */
    public String cancelRequest(int requestId) {
        RideRequest request = findRequest(requestId);
        if (request == null) return "This request no longer exists.";
        if (!request.getRiderId().equals(currentUser.getStudentId())) {
            return "You can only cancel your own requests.";
        }
        if (!request.isActive()) return "This request is already closed.";
        Ride ride = findRide(request.getRideId());

        boolean wasAccepted = request.getStatus() == RideRequest.Status.ACCEPTED;
        request.setStatus(RideRequest.Status.CANCELLED);
        boolean historySaved = true;
        if (wasAccepted && ride != null) {
            ride.setSeatsAvailable(ride.getSeatsAvailable() + 1);
            historySaved = recordHistory(ride, request.getRiderId(), "Passenger", "Cancelled");
        }
        return (saveRidesAndRequests() && historySaved) ? null : SAVE_ERROR;
    }

    public RideRequest findRequest(int requestId) {
        for (RideRequest r : requests) {
            if (r.getId() == requestId) return r;
        }
        return null;
    }

    public List<RideRequest> getRequestsForRide(int rideId) {
        List<RideRequest> result = new ArrayList<>();
        for (RideRequest r : requests) {
            if (r.getRideId() == rideId) result.add(r);
        }
        return result;
    }

    /** All requests made by a student, newest first. */
    public List<RideRequest> getRequestsByRider(String riderId) {
        List<RideRequest> result = new ArrayList<>();
        for (RideRequest r : requests) {
            if (r.getRiderId().equals(riderId)) result.add(r);
        }
        result.sort(Comparator.comparingInt(RideRequest::getId).reversed());
        return result;
    }

    public List<RideRequest> getActiveRequestsByRider(String riderId) {
        List<RideRequest> result = new ArrayList<>();
        for (RideRequest r : getRequestsByRider(riderId)) {
            if (r.isActive()) result.add(r);
        }
        return result;
    }

    public int countPendingForRide(int rideId) {
        return countRequests(rideId, RideRequest.Status.PENDING);
    }

    /** Pending requests waiting for this driver's answer on rides that are still active. */
    public int countPendingForDriver(String driverId) {
        int count = 0;
        for (Ride ride : rides) {
            if (ride.getDriverId().equals(driverId) && ride.getStatus() == Ride.Status.ACTIVE) {
                count += countPendingForRide(ride.getId());
            }
        }
        return count;
    }

    private int countRequests(int rideId, RideRequest.Status status) {
        int count = 0;
        for (RideRequest r : requests) {
            if (r.getRideId() == rideId && r.getStatus() == status) count++;
        }
        return count;
    }

    // ================================================================ history

    /** History rows of one student, newest first. See FileManager for the column order. */
    public List<String[]> getHistory(String userId) {
        List<String[]> result = new ArrayList<>();
        for (String[] row : fileManager.loadHistory()) {
            if (row[0].equals(userId)) result.add(row);
        }
        Collections.reverse(result);
        return result;
    }

    private boolean recordHistory(Ride ride, String userId, String role, String outcome) {
        String[] row = {
                userId, String.valueOf(ride.getId()), role, outcome,
                ride.getStartLocation(), ride.getDestination(),
                ride.getDate().toString(), ride.getTime().toString(),
                String.format(Locale.US, "%.2f", ride.getFare()),
                LocalDateTime.now().format(STAMP)
        };
        return fileManager.appendHistory(row);
    }

    // ================================================================ helpers

    private boolean saveRidesAndRequests() {
        boolean ridesSaved = fileManager.saveRides(rides);
        boolean requestsSaved = fileManager.saveRequests(requests);
        return ridesSaved && requestsSaved;
    }

    private int nextRideId() {
        int max = 0;
        for (Ride r : rides) max = Math.max(max, r.getId());
        return max + 1;
    }

    private int nextRequestId() {
        int max = 0;
        for (RideRequest r : requests) max = Math.max(max, r.getId());
        return max + 1;
    }
}
