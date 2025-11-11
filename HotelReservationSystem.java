import java.io.*;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.*;

/**
 * HotelReservationSystem.java
 *
 * Beginner-friendly console hotel reservation system for CodeAlpha internship Task 4.
 *
 * Save/Load is implemented via Java serialization into "hotel_data.ser".
 *
 * Main features:
 * - Room categories (Standard, Deluxe, Suite)
 * - Search availability for date range & category
 * - Book a room (simulate payment)
 * - Cancel reservation (simple refund)
 * - View bookings by name or reservation ID
 *
 * Single-file for simplicity.
 *
 * Compile: javac HotelReservationSystem.java
 * Run:     java HotelReservationSystem
 */
public class HotelReservationSystem {

    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);
        Hotel hotel = Hotel.loadFromFile("hotel_data.ser");
        if (hotel == null) {
            hotel = Hotel.createSampleHotel();
            System.out.println("No saved data found — starting with sample hotel.");
        } else {
            System.out.println("Loaded hotel data from disk.");
        }

        boolean running = true;
        while (running) {
            System.out.println("\n===== CodeAlpha Hotel Reservation System =====");
            System.out.println("1) Show all rooms");
            System.out.println("2) Search available rooms (by category & dates)");
            System.out.println("3) Book a room");
            System.out.println("4) Cancel reservation");
            System.out.println("5) View my bookings (by name or reservation ID)");
            System.out.println("6) Save data");
            System.out.println("7) Load data");
            System.out.println("8) Exit");
            System.out.print("Choose (1-8): ");

            int choice = safeReadInt(sc);
            switch (choice) {
                case 1:
                    hotel.printRooms();
                    break;
                case 2:
                    handleSearch(sc, hotel);
                    break;
                case 3:
                    handleBooking(sc, hotel);
                    break;
                case 4:
                    handleCancel(sc, hotel);
                    break;
                case 5:
                    handleViewBookings(sc, hotel);
                    break;
                case 6:
                    hotel.saveToFile("hotel_data.ser");
                    break;
                case 7:
                    Hotel loaded = Hotel.loadFromFile("hotel_data.ser");
                    if (loaded != null) {
                        hotel = loaded;
                        System.out.println("Loaded hotel data from file.");
                    } else {
                        System.out.println("Failed to load data (file not found or corrupt).");
                    }
                    break;
                case 8:
                    hotel.saveToFile("hotel_data.ser");
                    System.out.println("Data saved. Goodbye!");
                    running = false;
                    break;
                default:
                    System.out.println("Invalid. Try again.");
            }
        }

        sc.close();
    }

    /* --------- UI helpers --------- */

    private static void handleSearch(Scanner sc, Hotel hotel) {
        System.out.println("\n--- Search Available Rooms ---");
        RoomCategory category = pickCategory(sc);
        LocalDate[] dates = readDateRange(sc);
        if (dates == null) return;
        List<Room> available = hotel.findAvailableRooms(category, dates[0], dates[1]);
        if (available.isEmpty()) {
            System.out.println("No rooms available for that category and date range.");
        } else {
            System.out.println("Available rooms:");
            for (Room r : available) {
                System.out.println(r);
            }
        }
    }

    private static void handleBooking(Scanner sc, Hotel hotel) {
        System.out.println("\n--- Book a Room ---");
        RoomCategory category = pickCategory(sc);
        LocalDate[] dates = readDateRange(sc);
        if (dates == null) return;
        List<Room> available = hotel.findAvailableRooms(category, dates[0], dates[1]);
        if (available.isEmpty()) {
            System.out.println("No rooms available. Try different dates or category.");
            return;
        }
        System.out.println("Available rooms (pick a room id):");
        for (Room r : available) {
            System.out.println(r);
        }
        System.out.print("Enter room id to book: ");
        int roomId = safeReadInt(sc);
        Room chosen = hotel.getRoomById(roomId);
        if (chosen == null) {
            System.out.println("Invalid room id.");
            return;
        }
        if (!chosen.getCategory().equals(category)) {
            System.out.println("That room is not of the selected category.");
            return;
        }
        if (!hotel.isRoomAvailableForRange(roomId, dates[0], dates[1])) {
            System.out.println("Room no longer available for those dates.");
            return;
        }

        System.out.print("Enter your full name: ");
        String name = sc.nextLine().trim();
        System.out.print("Enter contact phone or email: ");
        String contact = sc.nextLine().trim();

        long nights = hotel.daysBetween(dates[0], dates[1]);
        double totalCost = nights * chosen.getPricePerNight();
        System.out.println("Booking " + nights + " nights. Total cost: ₹" + String.format("%.2f", totalCost));

        // simulate payment
        System.out.println("Enter simulated card number (16 digits) or press Enter to skip (pay on arrival): ");
        String card = sc.nextLine().trim();
        PaymentResult pay;
        if (!card.isEmpty()) {
            pay = Hotel.simulatePayment(card, totalCost);
            System.out.println("Payment status: " + (pay.success ? "PAID" : "FAILED") + ". Transaction ID: " + pay.transactionId);
            if (!pay.success) {
                System.out.println("Payment failed. Booking aborted.");
                return;
            }
        } else {
            pay = new PaymentResult(false, "PAY_ON_ARRIVAL");
            System.out.println("Payment deferred (pay on arrival). Reservation will be created but marked UNPAID.");
        }

        Reservation res = hotel.createReservation(chosen.getId(), name, contact, dates[0], dates[1], totalCost, pay.success, pay.transactionId);
        System.out.println("Reservation successful! Your reservation ID: " + res.getReservationId());
        System.out.println("Save data to disk (option 6) to persist this reservation.");
    }

    private static void handleCancel(Scanner sc, Hotel hotel) {
        System.out.println("\n--- Cancel Reservation ---");
        System.out.print("Enter reservation ID to cancel: ");
        String rid = sc.nextLine().trim();
        Reservation r = hotel.getReservationById(rid);
        if (r == null) {
            System.out.println("Reservation not found.");
            return;
        }
        System.out.println("Found reservation:\n" + r.detailedString(hotel));
        System.out.print("Confirm cancellation? (yes/no): ");
        String conf = sc.nextLine().trim().toLowerCase();
        if (!conf.equals("yes")) {
            System.out.println("Cancellation aborted.");
            return;
        }
        boolean refunded = hotel.cancelReservation(rid);
        if (refunded) {
            System.out.println("Reservation cancelled. Refund issued (simulated).");
        } else {
            System.out.println("Reservation cancelled. No refund (was unpaid or past policy).");
        }
    }

    private static void handleViewBookings(Scanner sc, Hotel hotel) {
        System.out.println("\n--- View Bookings ---");
        System.out.println("1) Search by customer name");
        System.out.println("2) Search by reservation ID");
        System.out.print("Choose (1-2): ");
        int opt = safeReadInt(sc);
        if (opt == 1) {
            System.out.print("Enter customer name (full or partial): ");
            String name = sc.nextLine().trim().toLowerCase();
            List<Reservation> list = hotel.findReservationsByName(name);
            if (list.isEmpty()) System.out.println("No reservations found.");
            else {
                for (Reservation r : list) {
                    System.out.println(r.detailedString(hotel));
                }
            }
        } else if (opt == 2) {
            System.out.print("Enter reservation ID: ");
            String rid = sc.nextLine().trim();
            Reservation r = hotel.getReservationById(rid);
            if (r == null) System.out.println("Not found.");
            else System.out.println(r.detailedString(hotel));
        } else {
            System.out.println("Invalid option.");
        }
    }

    private static RoomCategory pickCategory(Scanner sc) {
        System.out.println("Select category: 1) Standard  2) Deluxe  3) Suite");
        System.out.print("Choice (1-3): ");
        int c = safeReadInt(sc);
        switch (c) {
            case 1: return RoomCategory.STANDARD;
            case 2: return RoomCategory.DELUXE;
            case 3: return RoomCategory.SUITE;
            default:
                System.out.println("Invalid. Defaulting to Standard.");
                return RoomCategory.STANDARD;
        }
    }

    private static LocalDate[] readDateRange(Scanner sc) {
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("yyyy-MM-dd");
        try {
            System.out.print("Enter check-in date (YYYY-MM-DD): ");
            String in = sc.nextLine().trim();
            LocalDate checkIn = LocalDate.parse(in, fmt);
            System.out.print("Enter check-out date (YYYY-MM-DD) (check-out > check-in): ");
            String out = sc.nextLine().trim();
            LocalDate checkOut = LocalDate.parse(out, fmt);
            if (!checkOut.isAfter(checkIn)) {
                System.out.println("Check-out must be after check-in.");
                return null;
            }
            return new LocalDate[] { checkIn, checkOut };
        } catch (DateTimeParseException e) {
            System.out.println("Invalid date format. Use YYYY-MM-DD.");
            return null;
        }
    }

    /* safe read int */
    private static int safeReadInt(Scanner sc) {
        while (true) {
            String line = sc.nextLine().trim();
            try {
                return Integer.parseInt(line);
            } catch (NumberFormatException e) {
                System.out.print("Please enter a valid integer: ");
            }
        }
    }
}

/* ======= Domain classes ======= */

enum RoomCategory {
    STANDARD, DELUXE, SUITE
}

/** Room class */
class Room implements Serializable {
    private static final long serialVersionUID = 1L;
    private int id;
    private RoomCategory category;
    private int capacity; // number of guests
    private double pricePerNight;

    public Room(int id, RoomCategory category, int capacity, double pricePerNight) {
        this.id = id;
        this.category = category;
        this.capacity = capacity;
        this.pricePerNight = pricePerNight;
    }

    public int getId() { return id; }
    public RoomCategory getCategory() { return category; }
    public double getPricePerNight() { return pricePerNight; }

    @Override
    public String toString() {
        return "Room " + id + " | " + category + " | Capacity: " + capacity + " | Price/night: ₹" + String.format("%.2f", pricePerNight);
    }
}

/** Reservation */
class Reservation implements Serializable {
    private static final long serialVersionUID = 1L;
    private String reservationId; // unique
    private int roomId;
    private String customerName;
    private String contact;
    private LocalDate checkIn;
    private LocalDate checkOut;
    private double totalAmount;
    private boolean paid;
    private String paymentTransactionId;
    private LocalDate createdAt;

    public Reservation(String reservationId, int roomId, String customerName, String contact,
                       LocalDate checkIn, LocalDate checkOut, double totalAmount,
                       boolean paid, String paymentTransactionId) {
        this.reservationId = reservationId;
        this.roomId = roomId;
        this.customerName = customerName;
        this.contact = contact;
        this.checkIn = checkIn;
        this.checkOut = checkOut;
        this.totalAmount = totalAmount;
        this.paid = paid;
        this.paymentTransactionId = paymentTransactionId;
        this.createdAt = LocalDate.now();
    }

    public String getReservationId() { return reservationId; }
    public int getRoomId() { return roomId; }
    public String getCustomerName() { return customerName; }
    public LocalDate getCheckIn() { return checkIn; }
    public LocalDate getCheckOut() { return checkOut; }
    public double getTotalAmount() { return totalAmount; }
    public boolean isPaid() { return paid; }

    public void markCancelled() {
        // nothing special; Hotel will remove reservation from active list
    }

    public String briefString() {
        return reservationId + " | " + customerName + " | Room " + roomId + " | " + checkIn + " -> " + checkOut + " | ₹" + String.format("%.2f", totalAmount) + " | " + (paid ? "PAID" : "UNPAID");
    }

    public String detailedString(Hotel hotel) {
        Room r = hotel.getRoomById(roomId);
        String roomStr = (r == null) ? ("Room " + roomId) : r.toString();
        return "Reservation ID: " + reservationId +
                "\nCustomer: " + customerName +
                "\nContact: " + contact +
                "\n" + roomStr +
                "\nStay: " + checkIn + " to " + checkOut +
                "\nTotal: ₹" + String.format("%.2f", totalAmount) +
                "\nPaid: " + (paid ? ("Yes (Txn: " + paymentTransactionId + ")") : "No") +
                "\nCreated: " + createdAt +
                "\n";
    }
}

/** Payment result container */
class PaymentResult {
    boolean success;
    String transactionId;

    public PaymentResult(boolean success, String transactionId) {
        this.success = success;
        this.transactionId = transactionId;
    }
}

/** Hotel - holds rooms and reservations; provides core operations */
class Hotel implements Serializable {
    private static final long serialVersionUID = 1L;
    private List<Room> rooms;
    private Map<String, Reservation> reservations; // by reservationId

    public Hotel() {
        rooms = new ArrayList<>();
        reservations = new HashMap<>();
    }

    /* ---- sample hotel building ---- */
    public static Hotel createSampleHotel() {
        Hotel h = new Hotel();
        int id = 101;
        // add some standard rooms
        for (int i = 0; i < 6; i++) {
            h.rooms.add(new Room(id++, RoomCategory.STANDARD, 2, 2500 + i * 50));
        }
        // deluxe
        for (int i = 0; i < 4; i++) {
            h.rooms.add(new Room(id++, RoomCategory.DELUXE, 3, 4000 + i * 100));
        }
        // suites
        for (int i = 0; i < 2; i++) {
            h.rooms.add(new Room(id++, RoomCategory.SUITE, 4, 7500 + i * 300));
        }
        return h;
    }

    public Room getRoomById(int id) {
        for (Room r : rooms) if (r.getId() == id) return r;
        return null;
    }

    public void saveToFile(String filename) {
        try (FileOutputStream fos = new FileOutputStream(filename);
             ObjectOutputStream oos = new ObjectOutputStream(fos)) {
            oos.writeObject(this);
            System.out.println("Hotel data saved to " + filename);
        } catch (IOException e) {
            System.out.println("Error saving hotel data: " + e.getMessage());
        }
    }

    public static Hotel loadFromFile(String filename) {
        File f = new File(filename);
        if (!f.exists()) return null;
        try (FileInputStream fis = new FileInputStream(filename);
             ObjectInputStream ois = new ObjectInputStream(fis)) {
            Object obj = ois.readObject();
            if (obj instanceof Hotel) return (Hotel) obj;
            return null;
        } catch (IOException | ClassNotFoundException e) {
            System.out.println("Error loading hotel data: " + e.getMessage());
            return null;
        }
    }

    public void printRooms() {
        System.out.println("\n--- Rooms ---");
        for (Room r : rooms) {
            System.out.println(r);
        }
    }

    /** Find available rooms of a category for a date range (checkIn inclusive, checkOut exclusive) */
    public List<Room> findAvailableRooms(RoomCategory category, LocalDate checkIn, LocalDate checkOut) {
        List<Room> result = new ArrayList<>();
        for (Room r : rooms) {
            if (!r.getCategory().equals(category)) continue;
            if (isRoomAvailableForRange(r.getId(), checkIn, checkOut)) result.add(r);
        }
        return result;
    }

    /** Checks if room is free for given date range */
    public boolean isRoomAvailableForRange(int roomId, LocalDate checkIn, LocalDate checkOut) {
        for (Reservation res : reservations.values()) {
            if (res.getRoomId() != roomId) continue;
            // overlap check: [a,b) overlaps [c,d) if a < d && c < b
            LocalDate a = res.getCheckIn();
            LocalDate b = res.getCheckOut();
            if (a.isBefore(checkOut) && checkIn.isBefore(b)) {
                return false; // overlap
            }
        }
        return true;
    }

    /** Create reservation and add to map */
    public Reservation createReservation(int roomId, String name, String contact, LocalDate checkIn, LocalDate checkOut,
                                         double totalAmount, boolean paid, String paymentTxnId) {
        String rid = generateReservationId();
        Reservation r = new Reservation(rid, roomId, name, contact, checkIn, checkOut, totalAmount, paid, paymentTxnId);
        reservations.put(rid, r);
        return r;
    }

    public Reservation getReservationById(String id) {
        return reservations.get(id);
    }

    public List<Reservation> findReservationsByName(String namePartialLower) {
        List<Reservation> res = new ArrayList<>();
        String lower = namePartialLower.toLowerCase();
        for (Reservation r : reservations.values()) {
            if (r.getCustomerName().toLowerCase().contains(lower)) res.add(r);
        }
        return res;
    }

    /** Cancel reservation and return whether refund was issued (simple policy) */
    public boolean cancelReservation(String reservationId) {
        Reservation r = reservations.get(reservationId);
        if (r == null) return false;
        // simple refund policy: if paid and cancellation more than 2 days before checkin => refund true
        boolean refund = false;
        if (r.isPaid()) {
            LocalDate today = LocalDate.now();
            if (today.isBefore(r.getCheckIn().minusDays(2))) refund = true;
        }
        reservations.remove(reservationId);
        // (in real system, we'd create a refund transaction; here we just simulate)
        return refund;
    }

    private static String generateReservationId() {
        return "R" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
    }

    public long daysBetween(LocalDate a, LocalDate b) {
        return java.time.temporal.ChronoUnit.DAYS.between(a, b);
    }

    /* ---- payment simulation: a lightweight local simulation ---- */
    public static PaymentResult simulatePayment(String cardNumber, double amount) {
        // Basic validations: card length 12-19 digits
        String digits = cardNumber.replaceAll("\\s+", "");
        if (!digits.matches("\\d{12,19}")) {
            return new PaymentResult(false, "INVALID_CARD");
        }
        // pretend payment processing: if last digit even -> success, odd -> fail (deterministic mock)
        char last = digits.charAt(digits.length() - 1);
        boolean success = ((last - '0') % 2 == 0);
        String txn = "TXN" + System.currentTimeMillis();
        return new PaymentResult(success, txn);
    }
}

