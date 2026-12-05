package storage;

import model.Ride;
import model.RideRequest;
import model.User;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Reads and writes all application data from plain-text files in the "data" folder.
 * Every record is one line, and its fields are separated by the "|" character.
 * Lines that are empty, start with "#", or are damaged are skipped when loading.
 */
public class FileManager {

    private static final String SEP = "|";

    private static final String USERS_HEADER =
            "studentId|name|department|phone|email";
    private static final String RIDES_HEADER =
            "id|driverId|driverName|driverPhone|startLocation|destination|date|time|totalSeats|seatsAvailable|fare|notes|status";
    private static final String REQUESTS_HEADER =
            "id|rideId|riderId|riderName|riderPhone|requestedOn|status";
    private static final String HISTORY_HEADER =
            "userId|rideId|role|outcome|from|to|date|time|fare|recordedAt";

    private final File usersFile;
    private final File ridesFile;
    private final File requestsFile;
    private final File historyFile;

    public FileManager() {
        this("data");
    }

    public FileManager(String dataFolder) {
        File folder = new File(dataFolder);
        folder.mkdirs();
        usersFile = new File(folder, "users.txt");
        ridesFile = new File(folder, "rides.txt");
        requestsFile = new File(folder, "requests.txt");
        historyFile = new File(folder, "history.txt");

        // Create any missing file so the app never crashes on a fresh start.
        createIfMissing(usersFile, USERS_HEADER);
        createIfMissing(ridesFile, RIDES_HEADER);
        createIfMissing(requestsFile, REQUESTS_HEADER);
        createIfMissing(historyFile, HISTORY_HEADER);
    }

    // ---------------------------------------------------------------- users

    public List<User> loadUsers() {
        List<User> users = new ArrayList<>();
        Set<String> seenIds = new HashSet<>();
        for (String line : readLines(usersFile)) {
            String[] p = split(line, 5);
            if (p == null || !seenIds.add(p[0].toLowerCase())) continue; // damaged or duplicate
            users.add(new User(p[0], p[1], p[2], p[3], p[4]));
        }
        return users;
    }

    public boolean saveUsers(List<User> users) {
        List<String> lines = new ArrayList<>();
        for (User u : users) {
            lines.add(join(u.getStudentId(), u.getName(), u.getDepartment(), u.getPhone(), u.getEmail()));
        }
        return writeLines(usersFile, USERS_HEADER, lines);
    }

    // ---------------------------------------------------------------- rides

    public List<Ride> loadRides() {
        List<Ride> rides = new ArrayList<>();
        Set<Integer> seenIds = new HashSet<>();
        for (String line : readLines(ridesFile)) {
            Ride ride = parseRide(line);
            if (ride != null && seenIds.add(ride.getId())) rides.add(ride);
        }
        return rides;
    }

    public boolean saveRides(List<Ride> rides) {
        List<String> lines = new ArrayList<>();
        for (Ride r : rides) {
            lines.add(join(String.valueOf(r.getId()), r.getDriverId(), r.getDriverName(), r.getDriverPhone(),
                    r.getStartLocation(), r.getDestination(), r.getDate().toString(), r.getTime().toString(),
                    String.valueOf(r.getTotalSeats()), String.valueOf(r.getSeatsAvailable()),
                    String.format(Locale.US, "%.2f", r.getFare()), r.getNotes(), r.getStatus().name()));
        }
        return writeLines(ridesFile, RIDES_HEADER, lines);
    }

    private Ride parseRide(String line) {
        String[] p = split(line, 13);
        if (p == null) return null;
        try {
            return new Ride(Integer.parseInt(p[0]), p[1], p[2], p[3], p[4], p[5],
                    LocalDate.parse(p[6]), LocalTime.parse(p[7]),
                    Integer.parseInt(p[8]), Integer.parseInt(p[9]),
                    Double.parseDouble(p[10]), p[11], Ride.Status.valueOf(p[12]));
        } catch (RuntimeException e) {
            return null; // bad number, date or status: ignore this damaged line
        }
    }

    // ------------------------------------------------------------- requests

    public List<RideRequest> loadRequests() {
        List<RideRequest> requests = new ArrayList<>();
        Set<Integer> seenIds = new HashSet<>();
        for (String line : readLines(requestsFile)) {
            RideRequest request = parseRequest(line);
            if (request != null && seenIds.add(request.getId())) requests.add(request);
        }
        return requests;
    }

    public boolean saveRequests(List<RideRequest> requests) {
        List<String> lines = new ArrayList<>();
        for (RideRequest r : requests) {
            lines.add(join(String.valueOf(r.getId()), String.valueOf(r.getRideId()), r.getRiderId(),
                    r.getRiderName(), r.getRiderPhone(), r.getRequestedOn().toString(), r.getStatus().name()));
        }
        return writeLines(requestsFile, REQUESTS_HEADER, lines);
    }

    private RideRequest parseRequest(String line) {
        String[] p = split(line, 7);
        if (p == null) return null;
        try {
            return new RideRequest(Integer.parseInt(p[0]), Integer.parseInt(p[1]), p[2], p[3], p[4],
                    LocalDate.parse(p[5]), RideRequest.Status.valueOf(p[6]));
        } catch (RuntimeException e) {
            return null;
        }
    }

    // -------------------------------------------------------------- history

    /** Each history row has 10 fields, see HISTORY_HEADER. */
    public List<String[]> loadHistory() {
        List<String[]> rows = new ArrayList<>();
        for (String line : readLines(historyFile)) {
            String[] p = split(line, 10);
            if (p != null) rows.add(p);
        }
        return rows;
    }

    /** History is only ever added to, so a new row is appended to the end of the file. */
    public boolean appendHistory(String[] row) {
        try (BufferedWriter writer = new BufferedWriter(new FileWriter(historyFile, StandardCharsets.UTF_8, true))) {
            writer.write(join(row));
            writer.newLine();
            return true;
        } catch (IOException e) {
            System.err.println("Could not write history.txt: " + e.getMessage());
            return false;
        }
    }

    // -------------------------------------------------------------- helpers

    private void createIfMissing(File file, String header) {
        if (!file.exists() || file.length() == 0) {
            writeLines(file, header, new ArrayList<>());
        }
    }

    private List<String> readLines(File file) {
        List<String> lines = new ArrayList<>();
        if (!file.exists()) return lines;
        try (BufferedReader reader = new BufferedReader(new FileReader(file, StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                line = line.trim();
                if (!line.isEmpty() && !line.startsWith("#")) lines.add(line);
            }
        } catch (IOException e) {
            System.err.println("Could not read " + file.getName() + ": " + e.getMessage());
        }
        return lines;
    }

    private boolean writeLines(File file, String header, List<String> lines) {
        try (BufferedWriter writer = new BufferedWriter(new FileWriter(file, StandardCharsets.UTF_8))) {
            writer.write("# " + header);
            writer.newLine();
            for (String line : lines) {
                writer.write(line);
                writer.newLine();
            }
            return true;
        } catch (IOException e) {
            System.err.println("Could not write " + file.getName() + ": " + e.getMessage());
            return false;
        }
    }

    /** Splits one line into fields. Returns null if the line does not have the expected field count. */
    private String[] split(String line, int expectedFields) {
        String[] parts = line.split("\\|", -1);
        return parts.length == expectedFields ? parts : null;
    }

    private String join(String... fields) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < fields.length; i++) {
            if (i > 0) sb.append(SEP);
            sb.append(clean(fields[i]));
        }
        return sb.toString();
    }

    /** Removes characters that would break the one-line-per-record format. */
    private String clean(String text) {
        if (text == null) return "";
        return text.replace("|", "/").replace("\r", " ").replace("\n", " ").trim();
    }
}
