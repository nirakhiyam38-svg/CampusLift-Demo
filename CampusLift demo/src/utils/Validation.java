package utils;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;

/** Small helper methods used to check what the user types into the forms. */
public final class Validation {

    public static final int MAX_SEATS = 8;

    private Validation() { }

    public static boolean isBlank(String text) {
        return text == null || text.trim().isEmpty();
    }

    /** 7 to 15 digits, optional leading +. Spaces and hyphens are ignored. */
    public static boolean isValidPhone(String phone) {
        if (phone == null) return false;
        String cleaned = phone.replace(" ", "").replace("-", "");
        return cleaned.matches("\\+?\\d{7,15}");
    }

    public static boolean isValidEmail(String email) {
        return email != null && email.trim().matches("[\\w.+-]+@[\\w-]+(\\.[\\w-]+)+");
    }

    public static boolean isValidStudentId(String id) {
        return id != null && id.trim().matches("[A-Za-z0-9-]{3,20}");
    }

    /** Returns the date, or null if the text is not a real date in yyyy-MM-dd format. */
    public static LocalDate parseDate(String text) {
        if (text == null || !text.trim().matches("\\d{4}-\\d{2}-\\d{2}")) return null;
        try {
            return LocalDate.parse(text.trim());
        } catch (DateTimeParseException e) {
            return null;
        }
    }

    /** Returns the time, or null if the text is not a valid 24-hour time in HH:mm format. */
    public static LocalTime parseTime(String text) {
        if (text == null || !text.trim().matches("\\d{2}:\\d{2}")) return null;
        try {
            return LocalTime.parse(text.trim());
        } catch (DateTimeParseException e) {
            return null;
        }
    }

    /** Returns a seat count from 1 to MAX_SEATS, or -1 if the text is invalid. */
    public static int parseSeats(String text) {
        try {
            int seats = Integer.parseInt(text.trim());
            return (seats >= 1 && seats <= MAX_SEATS) ? seats : -1;
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    /** Returns the fare (0 or more), or -1 if the text is not a valid non-negative number. */
    public static double parseFare(String text) {
        try {
            double fare = Double.parseDouble(text.trim());
            return (fare >= 0 && !Double.isNaN(fare) && !Double.isInfinite(fare)) ? fare : -1;
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    /** Checks all profile fields. Returns an error message, or null if everything is fine. */
    public static String validateProfile(String id, String name, String department,
                                         String phone, String email) {
        if (isBlank(id) || isBlank(name) || isBlank(department) || isBlank(phone) || isBlank(email)) {
            return "Please fill in all profile fields.";
        }
        if (!isValidStudentId(id)) {
            return "Student ID may contain only letters, digits and hyphens (3-20 characters).";
        }
        if (!isValidPhone(phone)) {
            return "Please enter a valid phone number (7-15 digits, for example 01712345678).";
        }
        if (!isValidEmail(email)) {
            return "Please enter a valid email address.";
        }
        return null;
    }
}
