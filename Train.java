package Tra;

import java.sql.*;
import java.util.*;

public class Train {
    static Scanner sc = new Scanner(System.in);
    static Random random = new Random();
    static int previousSeat = -1;
    static int previousCoach = -1;
    static void initializeDatabase() {
        String checkSql = "SELECT COUNT(*) FROM train WHERE id = 1";
        String insertTrainSql = "INSERT INTO train (id, coach_count, cabins_added, berths_per_coach, avl_capacity, rac_capacity, wl_capacity) VALUES (1, 1, FALSE, 16, 14, 4, 2)";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement psCheck = con.prepareStatement(checkSql);
             ResultSet rs = psCheck.executeQuery()) {

            if (rs.next() && rs.getInt(1) == 0) {
                try (PreparedStatement psInsert = con.prepareStatement(insertTrainSql)) {
                    psInsert.executeUpdate();
                }
                insertDefaultBerthsForCoach(con, 1, false);
            }
        } catch (SQLException e) {
            System.out.println("DB Initialization Error: " + e.getMessage());
        }
    }
    static void insertDefaultBerthsForCoach(Connection con, int coachNo, boolean cabinsAdded) throws SQLException {
        String[] baseTypes = {
            "LB", "MB", "UB", "LB", "MB", "UB", "SL", "SU",
            "LB", "MB", "UB", "LB", "MB", "UB", "SL", "SU"
        };
        String sql = "INSERT IGNORE INTO coach_berths (coach_no, berth_no, berth_type, is_occupied) VALUES (?, ?, ?, FALSE)";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            for (int i = 1; i <= 16; i++) {
                ps.setInt(1, coachNo);
                ps.setInt(2, i);
                ps.setString(3, baseTypes[i - 1]);
                ps.addBatch();
            }
            if (cabinsAdded) {
                String[] extraTypes = {"LB", "MB", "UB"};
                for (int b = 17; b <= 28; b++) {
                    ps.setInt(1, coachNo);
                    ps.setInt(2, b);
                    ps.setString(3, extraTypes[(b - 17) % 3]);
                    ps.addBatch();
                }
            }
            ps.executeBatch();
        }
    }
    static long generatePNR() {
        return random.nextLong(1_000_000_000L, 10_000_000_000L);
    }
    static int[] getTrainConfig(Connection con) throws SQLException {
        String sql = "SELECT coach_count, cabins_added, berths_per_coach, avl_capacity, rac_capacity, wl_capacity FROM train WHERE id = 1";
        try (PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) {
                return new int[]{
                    rs.getInt("coach_count"),
                    rs.getBoolean("cabins_added") ? 1 : 0,
                    rs.getInt("berths_per_coach"),
                    rs.getInt("avl_capacity"),
                    rs.getInt("rac_capacity"),
                    rs.getInt("wl_capacity")
                };
            }
        }
        throw new SQLException("Train config missing!");
    }
    static String getNextStatus(Connection con, int coach, int avlCap, int racCap, int wlCap) throws SQLException {
        String sql = "SELECT current_status FROM bookings WHERE coach_no = ?";
        int cnf = 0, rac = 0, wl = 0;

        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, coach);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String st = rs.getString("current_status");
                    if (st.equals("CNF") || st.equals("AVL")) cnf++;
                    else if (st.startsWith("RAC")) rac++;
                    else if (st.startsWith("WL")) wl++;
                }
            }
        }
        if (cnf < avlCap) return "CNF";
        if (rac < racCap) return "RAC" + (rac + 1);
        if (wl < wlCap) return "WL" + (wl + 1);
        return "FULL";
    }
    static int findBerth(Connection con, String pref, int coach) throws SQLException {
        String sql = "SELECT berth_no FROM coach_berths WHERE coach_no = ? AND berth_type = ? AND is_occupied = FALSE ORDER BY berth_no LIMIT 1";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, coach);
            ps.setString(2, pref.toUpperCase());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    int bNo = rs.getInt("berth_no");
                    markBerthOccupied(con, coach, bNo, true);
                    return bNo;
                }
            }
        }
        return -1;
    }
    static int allocateBerth(Connection con, int coach) throws SQLException {
        String sql = "SELECT berth_no FROM coach_berths WHERE coach_no = ? AND is_occupied = FALSE AND berth_type <> 'SL' ORDER BY berth_no LIMIT 1";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, coach);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    int bNo = rs.getInt("berth_no");
                    markBerthOccupied(con, coach, bNo, true);
                    return bNo;
                }
            }
        }
        return -1;
    }
    static int findNearbyBerth(Connection con, int prevSeat, int coach) throws SQLException {
        String sqlAfter = "SELECT berth_no FROM coach_berths WHERE coach_no = ? AND berth_no > ? AND is_occupied = FALSE AND berth_type <> 'SL' ORDER BY berth_no LIMIT 1";
        try (PreparedStatement ps = con.prepareStatement(sqlAfter)) {
            ps.setInt(1, coach);
            ps.setInt(2, prevSeat);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    int bNo = rs.getInt("berth_no");
                    markBerthOccupied(con, coach, bNo, true);
                    return bNo;
                }
            }
        }
        return allocateBerth(con, coach);
    }
    static String getBerthType(Connection con, int coach, int berthNo) throws SQLException {
        String sql = "SELECT berth_type FROM coach_berths WHERE coach_no = ? AND berth_no = ?";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, coach);
            ps.setInt(2, berthNo);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getString("berth_type");
            }
        }
        return "Not Allocated";
    }
    static void markBerthOccupied(Connection con, int coach, int berthNo, boolean occupied) throws SQLException {
        String sql = "UPDATE coach_berths SET is_occupied = ? WHERE coach_no = ? AND berth_no = ?";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setBoolean(1, occupied);
            ps.setInt(2, coach);
            ps.setInt(3, berthNo);
            ps.executeUpdate();
        }
    }
    static void bookPassenger(long pnr) {
        Book passenger = new Book();
        System.out.println("Enter passenger name:");
        passenger.Name = sc.nextLine().trim();
        if (passenger.Name.isEmpty()) {
            passenger.Name = sc.nextLine().trim();
        }
        System.out.println("Enter passenger age:");
        passenger.age = sc.nextInt();
        sc.nextLine();

        if (passenger.age < 5) {
            System.out.println("No ticket is issued for infants below 5 years of age.");
            return;
        }

        System.out.println("Are you travelling with a kid? 1.Yes 0.No");
        int choic = sc.nextInt();
        sc.nextLine();
        passenger.travellingWithKid = (choic == 1);
        passenger.PNR = pnr;

        String preference = "";
        if (passenger.age > 60 || passenger.travellingWithKid) {
            preference = "LB";
        } else {
            System.out.println("Do you want berth preference? Press 1 for Yes and 0 for No");
            int choice = sc.nextInt();
            sc.nextLine();
            if (choice == 1) {
                System.out.println("Enter berth preference (LB/MB/UB/SL/SU):");
                preference = sc.nextLine().trim().toUpperCase();
                if (!List.of("LB", "MB", "UB", "SL", "SU").contains(preference)) {
                    System.out.println("Invalid berth preference");
                    return;
                }
            }
        }

        try (Connection con = DBConnection.getConnection()) {
            con.setAutoCommit(false);
            int[] cfg = getTrainConfig(con);
            int coachCount = cfg[0], avlCap = cfg[3], racCap = cfg[4], wlCap = cfg[5];
            int selectedCoach = -1;
            if (previousCoach != -1 && !getNextStatus(con, previousCoach, avlCap, racCap, wlCap).equals("FULL")) {
                selectedCoach = previousCoach;
            } else {
                for (int c = 1; c <= coachCount; c++) {
                    if (!getNextStatus(con, c, avlCap, racCap, wlCap).equals("FULL")) {
                        selectedCoach = c;
                        break;
                    }
                }
            }
            if (selectedCoach == -1) {
                System.out.println("All coaches are full");
                con.rollback();
                return;
            }
            passenger.coachNo = selectedCoach;
            passenger.BookingStatus = getNextStatus(con, selectedCoach, avlCap, racCap, wlCap);
            passenger.currentStatus = passenger.BookingStatus;
            if (passenger.BookingStatus.equals("CNF")) {
                int bookedSeatNo = -1;
                if (!preference.isEmpty()) {
                    bookedSeatNo = findBerth(con, preference, selectedCoach);
                    if (bookedSeatNo == -1) {
                        System.out.println("Preferred berth (" + preference + ") is not available. Allot another available berth? 1.Yes 0.No");
                        int confirm = sc.nextInt();
                        sc.nextLine();
                        if (confirm != 1) {
                            System.out.println("Booking cancelled by user.");
                            con.rollback();
                            return;
                        }
                    }
                }
                if (bookedSeatNo == -1 && previousSeat != -1 && previousCoach == selectedCoach) {
                    bookedSeatNo = findNearbyBerth(con, previousSeat, selectedCoach);
                }
                if (bookedSeatNo == -1) {
                    bookedSeatNo = allocateBerth(con, selectedCoach);
                }
                if (bookedSeatNo == -1) {
                    System.out.println("No confirmed berth available");
                    con.rollback();
                    return;
                }

                previousSeat = bookedSeatNo;
                previousCoach = selectedCoach;
                passenger.berthNo = bookedSeatNo;
                passenger.BerthType = getBerthType(con, selectedCoach, bookedSeatNo);

                System.out.println("Coach Number: " + selectedCoach);
                System.out.println("Seat Number: " + bookedSeatNo);
                System.out.println("Berth Type: " + passenger.BerthType);
            } else {
                passenger.berthNo = null;
                passenger.BerthType = "Not Allocated";
            }

            String insertSql = "INSERT INTO bookings (pnr, passenger_name, age, travelling_with_kid, coach_no, berth_no, berth_type, booking_status, current_status) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)";
            try (PreparedStatement ps = con.prepareStatement(insertSql)) {
                ps.setLong(1, passenger.PNR);
                ps.setString(2, passenger.Name);
                ps.setInt(3, passenger.age);
                ps.setBoolean(4, passenger.travellingWithKid);
                ps.setInt(5, passenger.coachNo);
                if (passenger.berthNo != null) {
                    ps.setInt(6, passenger.berthNo);
                } else {
                    ps.setNull(6, Types.INTEGER);
                }
                ps.setString(7, passenger.BerthType);
                ps.setString(8, passenger.BookingStatus);
                ps.setString(9, passenger.currentStatus);
                ps.executeUpdate();
            }

            con.commit();
            System.out.println("Booking successful!");
            System.out.println("PNR Number: " + passenger.PNR);
            System.out.println("Coach Number: " + passenger.coachNo);
            System.out.println("Booking Status: " + passenger.BookingStatus);

        } catch (SQLException e) {
            System.out.println("Booking Error: " + e.getMessage());
        }
    }
    static void checkPNR() {
        System.out.println("Enter your PNR number:");
        long pnr = sc.nextLong();
        sc.nextLine();
        String sql = "SELECT * FROM bookings WHERE pnr = ? ORDER BY booking_seq";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setLong(1, pnr);
            try (ResultSet rs = ps.executeQuery()) {
                boolean found = false;
                int serial = 1;
                while (rs.next()) {
                    if (!found) {
                        System.out.println("PNR - " + pnr);
                        System.out.println("S No.\tName\tAge\tBooking status\tCurrent Status\tCoach\tBerth");
                        found = true;
                    }
                    int bNo = rs.getInt("berth_no");
                    boolean hasBerth = !rs.wasNull();
                    String bType = rs.getString("berth_type");
                    String berth = hasBerth ? (bNo + "/" + bType) : "--";
                    System.out.printf("%d\t%s\t%d\t%s\t\t%s\t\t%d\t%s%n",
                            serial++,
                            rs.getString("passenger_name"),
                            rs.getInt("age"),
                            rs.getString("booking_status"),
                            rs.getString("current_status"),
                            rs.getInt("coach_no"),
                            berth);
                }
                if (!found) {
                    System.out.println("Invalid PNR number");
                }
            }
        } catch (SQLException e) {
            System.out.println("Error checking PNR: " + e.getMessage());
        }
    }
    static void groupBooking() {
        previousSeat = -1;
        previousCoach = -1;
        System.out.println("Enter number of passengers:");
        int num = sc.nextInt();
        sc.nextLine();
        try (Connection con = DBConnection.getConnection()) {
            int[] cfg = getTrainConfig(con);
            int totalCapPerCoach = cfg[3] + cfg[4] + cfg[5];
            int maxTrainCap = totalCapPerCoach * cfg[0];
            int activeCount = 0;
            try (PreparedStatement ps = con.prepareStatement("SELECT COUNT(*) FROM bookings");
                 ResultSet rs = ps.executeQuery()) {
                if (rs.next()) activeCount = rs.getInt(1);
            }
            if (num <= 0 || activeCount + num > maxTrainCap) {
                System.out.println("Invalid passenger count or insufficient seats");
                return;
            }
        } catch (SQLException e) {
            System.out.println("DB Error: " + e.getMessage());
            return;
        }
        long pnr = generatePNR();
        System.out.println("Your Group PNR is: " + pnr);
        for (int i = 0; i < num; i++) {
            System.out.println("Enter details for passenger " + (i + 1));
            bookPassenger(pnr);
        }
        previousSeat = -1;
        previousCoach = -1;
    }
    static void getCurrentStatus() {
        System.out.println("Enter your PNR number:");
        long pnr = sc.nextLong();
        sc.nextLine();
        String sql = "SELECT passenger_name, coach_no, current_status, berth_no FROM bookings WHERE pnr = ? ORDER BY booking_seq";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setLong(1, pnr);
            try (ResultSet rs = ps.executeQuery()) {
                boolean found = false;
                while (rs.next()) {
                    found = true;
                    int bNo = rs.getInt("berth_no");
                    if (rs.wasNull()) bNo = -1;
                    System.out.println("Passenger: " + rs.getString("passenger_name"));
                    System.out.println("Coach Number: " + rs.getInt("coach_no"));
                    System.out.println("Current Status: " + rs.getString("current_status"));
                    System.out.println("Berth Number: " + bNo);
                    System.out.println("-------------------------");
                }
                if (!found) System.out.println("PNR not found");
            }
        } catch (SQLException e) {
            System.out.println("Error: " + e.getMessage());
        }
    }
    static void cancellation() {
        System.out.println("Enter your PNR number:");
        long pnr = sc.nextLong();
        sc.nextLine();
        try (Connection con = DBConnection.getConnection()) {
            con.setAutoCommit(false);
            List<Book> matches = new ArrayList<>();
            String fetchSql = "SELECT * FROM bookings WHERE pnr = ? ORDER BY booking_seq";
            try (PreparedStatement ps = con.prepareStatement(fetchSql)) {
                ps.setLong(1, pnr);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        Book b = new Book();
                        b.bookingSeq = rs.getInt("booking_seq");
                        b.PNR = rs.getLong("pnr");
                        b.Name = rs.getString("passenger_name");
                        b.age = rs.getInt("age");
                        b.coachNo = rs.getInt("coach_no");
                        int bNo = rs.getInt("berth_no");
                        b.berthNo = rs.wasNull() ? null : bNo;
                        b.BerthType = rs.getString("berth_type");
                        b.BookingStatus = rs.getString("booking_status");
                        b.currentStatus = rs.getString("current_status");
                        matches.add(b);
                    }
                }
            }
            if (matches.isEmpty()) {
                System.out.println("Invalid PNR number");
                return;
            }
            System.out.println("PNR - " + pnr);
            System.out.println("S No.\tName\tAge\tBooking Status\tCurrent Status\tBerth");
            for (int k = 0; k < matches.size(); k++) {
                Book b = matches.get(k);
                String berthInfo = (b.berthNo != null) ? (b.berthNo + "/" + b.BerthType) : "--";
                System.out.printf("%d\t%s\t%d\t%s\t\t%s\t\t%s%n",
                        (k + 1), b.Name, b.age, b.BookingStatus, b.currentStatus, berthInfo);
            }
            System.out.println("Enter number of passengers to cancel:");
            int toCancelCount = sc.nextInt();
            sc.nextLine();
            if (toCancelCount <= 0 || toCancelCount > matches.size()) {
                System.out.println("Invalid serial count");
                return;
            }
            List<int[]> releasedBerths = new ArrayList<>();
            Set<Integer> cancelledSeqs = new HashSet<>();
            for (int c = 0; c < toCancelCount; c++) {
                System.out.println("Enter serial number (1 to " + matches.size() + "):");
                int serial = sc.nextInt();
                sc.nextLine();
                if (serial < 1 || serial > matches.size()) {
                    System.out.println("Skipping invalid serial: " + serial);
                    continue;
                }
                Book target = matches.get(serial - 1);
                if (cancelledSeqs.contains(target.bookingSeq)) {
                    System.out.println("Serial " + serial + " already cancelled");
                    continue;
                }
                cancelledSeqs.add(target.bookingSeq);
                boolean heldBerth = target.currentStatus.equals("CNF") || target.currentStatus.equals("AVL");
                System.out.println("Ticket cancelled for " + target.Name);
                try (PreparedStatement psDel = con.prepareStatement("DELETE FROM bookings WHERE booking_seq = ?")) {
                    psDel.setInt(1, target.bookingSeq);
                    psDel.executeUpdate();
                }
                if (heldBerth && target.berthNo != null) {
                    markBerthOccupied(con, target.coachNo, target.berthNo, false);
                    releasedBerths.add(new int[]{target.coachNo, target.berthNo});
                }
            }
            int[] cfg = getTrainConfig(con);
            for (int[] rb : releasedBerths) {
                upgradeTickets(con, rb[1], rb[0], cfg[4], cfg[5]);
            }
            if (releasedBerths.isEmpty()) {
                shiftWaitingList(con, cfg[0], cfg[4], cfg[5]);
            }
            con.commit();
            System.out.println("Cancellation process completed and database updated.");
        } catch (SQLException e) {
            System.out.println("Cancellation Error: " + e.getMessage());
        }
    }
    static void upgradeTickets(Connection con, int berthNo, int coach, int racCap, int wlCap) throws SQLException {
        String sql = "SELECT booking_seq, passenger_name FROM bookings WHERE coach_no = ? AND current_status LIKE 'RAC%' ORDER BY booking_seq ASC LIMIT 1";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, coach);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    int seq = rs.getInt("booking_seq");
                    String name = rs.getString("passenger_name");
                    String bType = getBerthType(con, coach, berthNo);

                    markBerthOccupied(con, coach, berthNo, true);

                    String updSql = "UPDATE bookings SET current_status = 'CNF', berth_no = ?, berth_type = ? WHERE booking_seq = ?";
                    try (PreparedStatement psUpd = con.prepareStatement(updSql)) {
                        psUpd.setInt(1, berthNo);
                        psUpd.setString(2, bType);
                        psUpd.setInt(3, seq);
                        psUpd.executeUpdate();
                    }
                    System.out.println("RAC passenger " + name + " upgraded to CNF (" + berthNo + "/" + bType + ") in Coach " + coach);
                }
            }
        }
        int[] cfg = getTrainConfig(con);
        shiftWaitingList(con, cfg[0], racCap, wlCap);
    }
    static void shiftWaitingList(Connection con, int coachCount, int racCap, int wlCap) throws SQLException {
        String fetchSql = "SELECT booking_seq FROM bookings WHERE coach_no = ? AND (current_status LIKE 'RAC%' OR current_status LIKE 'WL%') ORDER BY booking_seq ASC";
        String updSql = "UPDATE bookings SET current_status = ? WHERE booking_seq = ?";

        for (int coach = 1; coach <= coachCount; coach++) {
            List<Integer> seqs = new ArrayList<>();
            try (PreparedStatement ps = con.prepareStatement(fetchSql)) {
                ps.setInt(1, coach);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) seqs.add(rs.getInt("booking_seq"));
                }
            }
            int racAssigned = 0, wlAssigned = 0;
            try (PreparedStatement psUpd = con.prepareStatement(updSql)) {
                for (int seq : seqs) {
                    String newStatus;
                    if (racAssigned < racCap) {
                        racAssigned++;
                        newStatus = "RAC" + racAssigned;
                    } else if (wlAssigned < wlCap) {
                        wlAssigned++;
                        newStatus = "WL" + wlAssigned;
                    } else {
                        continue;
                    }
                    psUpd.setString(1, newStatus);
                    psUpd.setInt(2, seq);
                    psUpd.addBatch();
                }
                psUpd.executeBatch();
            }
        }
    }
    static void addCabins() {
        try (Connection con = DBConnection.getConnection()) {
            con.setAutoCommit(false);
            int[] cfg = getTrainConfig(con);
            if (cfg[1] == 1) {
                System.out.println("Two cabins are already added!");
                return;
            }
            int coachCount = cfg[0];
            String[] extraTypes = {"LB", "MB", "UB"};
            String insBerthSql = "INSERT INTO coach_berths (coach_no, berth_no, berth_type, is_occupied) VALUES (?, ?, ?, FALSE)";
            try (PreparedStatement ps = con.prepareStatement(insBerthSql)) {
                for (int c = 1; c <= coachCount; c++) {
                    for (int b = 17; b <= 28; b++) {
                        ps.setInt(1, c);
                        ps.setInt(2, b);
                        ps.setString(3, extraTypes[(b - 17) % 3]);
                        ps.addBatch();
                    }
                }
                ps.executeBatch();
            }
            String updTrainSql = "UPDATE train SET cabins_added = TRUE, berths_per_coach = 28, avl_capacity = 26, rac_capacity = 8, wl_capacity = 4 WHERE id = 1";
            try (PreparedStatement ps = con.prepareStatement(updTrainSql)) {
                ps.executeUpdate();
            }
            String fetchQueue = "SELECT booking_seq, passenger_name FROM bookings WHERE coach_no = ? AND (current_status LIKE 'RAC%' OR current_status LIKE 'WL%') ORDER BY booking_seq ASC";
            String updBook = "UPDATE bookings SET current_status = 'CNF', berth_no = ?, berth_type = ? WHERE booking_seq = ?";
            for (int c = 1; c <= coachCount; c++) {
                try (PreparedStatement ps = con.prepareStatement(fetchQueue)) {
                    ps.setInt(1, c);
                    try (ResultSet rs = ps.executeQuery()) {
                        while (rs.next()) {
                            int berth = allocateBerth(con, c);
                            if (berth != -1) {
                                int seq = rs.getInt("booking_seq");
                                String name = rs.getString("passenger_name");
                                String bType = getBerthType(con, c, berth);
                                try (PreparedStatement psUpd = con.prepareStatement(updBook)) {
                                    psUpd.setInt(1, berth);
                                    psUpd.setString(2, bType);
                                    psUpd.setInt(3, seq);
                                    psUpd.executeUpdate();
                                }
                                System.out.println(name + " upgraded to CNF in Coach " + c + ". Berth: " + berth);
                            }
                        }
                    }
                }
            }
            con.commit();
            System.out.println("Two new cabins added successfully!");
        } catch (SQLException e) {
            System.out.println("Add Cabins Error: " + e.getMessage());
        }
    }
    static void addNewCoach() {
        try (Connection con = DBConnection.getConnection()) {
            con.setAutoCommit(false);
            int[] cfg = getTrainConfig(con);
            if (cfg[0] >= 2) {
                System.out.println("New coach already added!");
                return;
            }
            boolean cabinsAdded = (cfg[1] == 1);
            try (PreparedStatement ps = con.prepareStatement("UPDATE train SET coach_count = 2 WHERE id = 1")) {
                ps.executeUpdate();
            }
            insertDefaultBerthsForCoach(con, 2, cabinsAdded);
            con.commit();
            System.out.println("New coach added successfully!");
            System.out.println("Coach 2 has the same berth configuration as Coach 1.");
        } catch (SQLException e) {
            System.out.println("Add Coach Error: " + e.getMessage());
        }
    }
    static void displayAvailability() {
        try (Connection con = DBConnection.getConnection()) {
            int[] cfg = getTrainConfig(con);
            int coachCount = cfg[0];
            String sql = "SELECT " +
                         "SUM(CASE WHEN is_occupied = FALSE AND berth_type <> 'SL' THEN 1 ELSE 0 END) AS avail, " +
                         "SUM(CASE WHEN is_occupied = TRUE THEN 1 ELSE 0 END) AS occ " +
                         "FROM coach_berths WHERE coach_no = ?";

            for (int c = 1; c <= coachCount; c++) {
                try (PreparedStatement ps = con.prepareStatement(sql)) {
                    ps.setInt(1, c);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (rs.next()) {
                            System.out.println("\nCoach " + c);
                            System.out.println("Available Berths: " + rs.getInt("avail"));
                            System.out.println("Occupied Berths: " + rs.getInt("occ"));
                        }
                    }
                }
            }
        } catch (SQLException e) {
            System.out.println("Availability Error: " + e.getMessage());
        }
    }
    public static void main(String[] args) {
        initializeDatabase();
        while (true) {
            System.out.println("\nEnter your choice");
            System.out.println("1.Booking for individual");
            System.out.println("2.PNR Checking");
            System.out.println("3.Group Booking");
            System.out.println("4.Get Ticket Current Status");
            System.out.println("5.Cancellation");
            System.out.println("6.Add 2 Cabins");
            System.out.println("7.Add New Coach");
            System.out.println("8.Display Availability");
            System.out.println("9.Exit");
            int n = sc.nextInt();
            sc.nextLine();
            switch (n) {
                case 1:
                    System.out.println("Individual Booking");
                    bookPassenger(generatePNR());
                    break;
                case 2:
                    checkPNR();
                    break;
                case 3:
                    groupBooking();
                    break;
                case 4:
                    getCurrentStatus();
                    break;
                case 5:
                    cancellation();
                    break;
                case 6:
                    addCabins();
                    break;
                case 7:
                    addNewCoach();
                    break;
                case 8:
                    displayAvailability();
                    break;
                case 9:
                    System.out.println("Thank you for using ZOHO Railways!");
                    sc.close();
                    return;
                default:
                    System.out.println("Invalid choice");
            }
        }
    }
}