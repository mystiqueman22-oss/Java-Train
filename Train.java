package Tra;

import java.util.HashMap;
import java.util.Map;
import java.util.Random;
import java.util.Scanner;

public class Train {
    static Scanner sc = new Scanner(System.in);
    static Map<Integer, String> seat = new HashMap<>();
    static Book[] s = new Book[100];
    static int cap = 16;
    static int[][] arr = new int[3][29];
    static int avlCapacity = 14;
    static int racCapacity = 4;
    static int wlCapacity = 2;
    static int totalCapacity = 20;
    static boolean cabinsAdded = false;
    static int count = 0;
    static int activeBookings = 0;
    static int previousSeat = -1;
    static int coachCount = 1;
    static int previousCoach = -1;
    static int nextBookingSeq = 1;
    static Random random = new Random();
    static {
        seat.put(1, "LB");
        seat.put(2, "MB");
        seat.put(3, "UB");
        seat.put(4, "LB");
        seat.put(5, "MB");
        seat.put(6, "UB");
        seat.put(7, "SL");
        seat.put(8, "SU");
        seat.put(9, "LB");
        seat.put(10, "MB");
        seat.put(11, "UB");
        seat.put(12, "LB");
        seat.put(13, "MB");
        seat.put(14, "UB");
        seat.put(15, "SL");
        seat.put(16, "SU");
    }
    static long generatePNR() {
        return random.nextLong(1_000_000_000L, 10_000_000_000L);
    }
    static int findFreeSlot() {
        for (int i = 0; i < count; i++) {
            if (s[i] == null) {
                return i;
            }
        }
        if (count < s.length) {
            return count;
        }
        return -1;
    }
    static void storePassenger(Book passenger) {
        int index = findFreeSlot();
        if (index == -1) {
            System.out.println("Booking storage is full");
            return;
        }
        passenger.bookingSeq = nextBookingSeq++;
        s[index] = passenger;
        if (index == count) {
            count++;
        }
    }
    static int findBerth(String pref, int coach) {
        for (int i = 1; i <= cap; i++) {
            if (seat.containsKey(i) && seat.get(i).equalsIgnoreCase(pref) && arr[coach][i] == 0) {
                arr[coach][i] = 1;
                return i;
            }
        }
        return -1;
    }
    static int allocateBerth(int coach) {
        for (int i = 1; i <= cap; i++) {
            if (seat.containsKey(i) && arr[coach][i] == 0 && !seat.get(i).equals("SL")) {
                arr[coach][i] = 1;
                return i;
            }
        }
        return -1;
    }
    static int findNearbyBerth(int prevSeat, int coach) {
        for (int i = prevSeat + 1; i <= cap; i++) {
            if (seat.containsKey(i) && arr[coach][i] == 0 && !seat.get(i).equals("SL")) {
                arr[coach][i] = 1;
                return i;
            }
        }
        for (int i = 1; i <= cap; i++) {
            if (seat.containsKey(i) && arr[coach][i] == 0 && !seat.get(i).equals("SL")) {
                arr[coach][i] = 1;
                return i;
            }
        }
        return allocateBerth(coach);
    }
    static String getNextStatus(int ticketbooked, int coach) {
        int cnf = 0;
        int rac = 0;
        int wl = 0;
        for (int i = 0; i < count; i++) {
            if (s[i] != null && s[i].coachNo == coach) {
                if (s[i].currentStatus.equals("CNF") || s[i].currentStatus.equals("AVL")) {
                    cnf++;
                } else if (s[i].currentStatus.startsWith("RAC")) {
                    rac++;
                } else if (s[i].currentStatus.startsWith("WL")) {
                    wl++;
                }
            }
        }
        if (cnf < avlCapacity) {
            return "CNF";
        } else if (rac < racCapacity) {
            return "RAC" + (rac + 1);
        } else if (wl < wlCapacity) {
            return "WL" + (wl + 1);
        }
        return "FULL";
    }
    static void bookPassenger(long pnr) {
        if (findFreeSlot() == -1) {
            System.out.println("Booking storage is full");
            return;
        }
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
                if (!seat.containsValue(preference)) {
                    System.out.println("Invalid berth preference");
                    return;
                }
            }
        }
        int selectedCoach = -1;
        if (previousCoach != -1 && !getNextStatus(activeBookings + 1, previousCoach).equals("FULL")) {
            selectedCoach = previousCoach;
        } else {
            for (int c = 1; c <= coachCount; c++) {
                if (!getNextStatus(activeBookings + 1, c).equals("FULL")) {
                    selectedCoach = c;
                    break;
                }
            }
        }
        if (selectedCoach == -1) {
            System.out.println("All coaches are full");
            return;
        }
        passenger.coachNo = selectedCoach;
        passenger.bookticket(activeBookings + 1, passenger);
        if (passenger.BookingStatus.equals("FULL")) {
            System.out.println("Train is completely full");
            return;
        }
        if (passenger.BookingStatus.equals("CNF")) {
            int bookedSeatNo = -1;
            if (!preference.isEmpty()) {
                bookedSeatNo = findBerth(preference, selectedCoach);
                if (bookedSeatNo == -1) {
                    System.out.println("Preferred berth (" + preference + ") is not available. Allot another available berth? 1.Yes 0.No");
                    int confirm = sc.nextInt();
                    sc.nextLine();
                    if (confirm != 1) {
                        System.out.println("Booking cancelled by user.");
                        return;
                    }
                }
            }
            if (bookedSeatNo == -1 && previousSeat != -1 && previousCoach == selectedCoach) {
                bookedSeatNo = findNearbyBerth(previousSeat, selectedCoach);
            }
            if (bookedSeatNo == -1) {
                bookedSeatNo = allocateBerth(selectedCoach);
            }
            if (bookedSeatNo == -1) {
                System.out.println("No confirmed berth available");
                return;
            }
            previousSeat = bookedSeatNo;
            previousCoach = selectedCoach;
            passenger.berthNo = bookedSeatNo;
            passenger.BerthType = seat.get(bookedSeatNo);
            System.out.println("Coach Number: " + selectedCoach);
            System.out.println("Seat Number: " + bookedSeatNo);
            System.out.println("Berth Type: " + passenger.BerthType);
        }
        passenger.currentStatus = passenger.BookingStatus;
        activeBookings++;
        storePassenger(passenger);
        System.out.println("Booking successful!");
        System.out.println("PNR Number: " + passenger.PNR);
        System.out.println("Coach Number: " + passenger.coachNo);
        System.out.println("Booking Status: " + passenger.BookingStatus);
    }
    static void displayDetails(Book passenger) {
        System.out.println("PNR: " + passenger.PNR);
        System.out.println("Name: " + passenger.Name);
        System.out.println("Age: " + passenger.age);
        System.out.println("Current Status: " + passenger.currentStatus);
        System.out.println("Booking Status: " + passenger.BookingStatus);
        System.out.println("Berth Type: " + passenger.BerthType);
        System.out.println("Berth Number: " + passenger.berthNo);
    }
    static void checkPNR() {
        System.out.println("Enter your PNR number:");
        long pnr = sc.nextLong();
        sc.nextLine();
        boolean found = false;
        for (int i = 0; i < count; i++) {
            if (s[i] != null && s[i].PNR == pnr) {
                System.out.println("PNR - " + pnr);
                System.out.println("S No.\tName\tAge\tBooking status\tCurrent Status\tBerth");
                int serial = 1;
                for (int j = 0; j < count; j++) {
                    if (s[j] != null && s[j].PNR == pnr) {
                        Book b = s[j];
                        String berth = (b.berthNo > 0 && b.BerthType != null && !b.BerthType.equals("Not Allocated"))
                                ? (b.berthNo + "/" + b.BerthType)
                                : "--";
                        System.out.printf("%d\t%s\t%d\t%s\t\t%s\t\t%s%n",
                                serial++, b.Name, b.age, b.BookingStatus, b.currentStatus, berth);
                    }
                }
                found = true;
                break;
            }
        }
        if (!found) {
            System.out.println("Invalid PNR number");
        }
    }

    static void groupBooking() {
        previousSeat = -1;
        previousCoach = -1;
        System.out.println("Enter number of passengers:");
        int num = sc.nextInt();
        sc.nextLine();
        if (num <= 0 || activeBookings + num > totalCapacity * coachCount) {
            System.out.println("Invalid passenger count or insufficient seats");
            return;
        }
        int availableSlots = 0;
        for (Book b : s) {
            if (b == null) {
                availableSlots++;
            }
        }
        if (availableSlots < num) {
            System.out.println("Booking storage is full");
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
        boolean found = false;
        for (int i = 0; i < count; i++) {
            if (s[i] != null && s[i].PNR == pnr) {
                System.out.println("Passenger: " + s[i].Name);
                System.out.println("Coach Number: " + s[i].coachNo);
                System.out.println("Current Status: " + s[i].currentStatus);
                System.out.println("Berth Number: " + s[i].berthNo);
                found = true;
            }
        }
        if (!found) {
            System.out.println("PNR not found");
        }
    }

    static void cancellation() {
        System.out.println("Enter your PNR number:");
        long pnr = sc.nextLong();
        sc.nextLine();

        int[] matches = new int[count];
        int matchCount = 0;
        for (int i = 0; i < count; i++) {
            if (s[i] != null && s[i].PNR == pnr) {
                matches[matchCount++] = i;
            }
        }

        if (matchCount == 0) {
            System.out.println("Invalid PNR number");
            return;
        }

        System.out.println("PNR - " + pnr);
        System.out.println("S No.\tName\tAge\tBooking Status\tCurrent Status\tBerth");
        for (int k = 0; k < matchCount; k++) {
            Book b = s[matches[k]];
            String berthInfo = (b.berthNo > 0 && b.BerthType != null && !b.BerthType.equals("Not Allocated"))
                    ? (b.berthNo + "/" + b.BerthType)
                    : "--";
            System.out.printf("%d\t%s\t%d\t%s\t\t%s\t\t%s%n",
                    (k + 1), b.Name, b.age, b.BookingStatus, b.currentStatus, berthInfo);
        }

        System.out.println("Enter number of passengers to cancel:");
        int toCancelCount = sc.nextInt();
        sc.nextLine();
        if (toCancelCount <= 0 || toCancelCount > matchCount) {
            System.out.println("Invalid serial count");
            return;
        }

        int[] releasedSeats = new int[toCancelCount];
        int[] releasedCoaches = new int[toCancelCount];
        int releasedCount = 0;

        for (int c = 0; c < toCancelCount; c++) {
            System.out.println("Enter serial number (1 to " + matchCount + "):");
            int serial = sc.nextInt();
            sc.nextLine();
            if (serial < 1 || serial > matchCount) {
                System.out.println("Skipping invalid serial: " + serial);
                continue;
            }
            int idx = matches[serial - 1];
            if (s[idx] == null) {
                System.out.println("Serial " + serial + " already cancelled");
                continue;
            }

            Book target = s[idx];
            int berthNo = target.berthNo;
            int coach = target.coachNo;
            boolean heldBerth = target.currentStatus.equals("CNF") || target.currentStatus.equals("AVL");

            System.out.println("Ticket cancelled for " + target.Name);
            if (heldBerth && berthNo > 0) {
                arr[coach][berthNo] = 0;
                releasedSeats[releasedCount] = berthNo;
                releasedCoaches[releasedCount] = coach;
                releasedCount++;
            }

            s[idx] = null;
            if (activeBookings > 0) {
                activeBookings--;
            }
        }

        for (int i = 0; i < releasedCount; i++) {
            upgradeTickets(releasedSeats[i], releasedCoaches[i]);
        }

        if (releasedCount == 0) {
            shiftWaitingList();
        }

        int remaining = 0;
        for (int i = 0; i < count; i++) {
            if (s[i] != null && s[i].PNR == pnr) {
                remaining++;
            }
        }

        if (remaining == 0) {
            System.out.println("PNR " + pnr + " has been completely cancelled.");
        } else {
            System.out.println("Remaining passengers under PNR " + pnr + ":");
            for (int i = 0; i < count; i++) {
                if (s[i] != null && s[i].PNR == pnr) {
                    displayDetails(s[i]);
                }
            }
        }
    }

    static void upgradeTickets(int berthNo, int coach) {
        int earliestRacIdx = -1;
        int earliestSeq = Integer.MAX_VALUE;

        for (int i = 0; i < count; i++) {
            if (s[i] != null
                    && s[i].coachNo == coach
                    && s[i].currentStatus.startsWith("RAC")
                    && s[i].bookingSeq < earliestSeq) {
                earliestSeq = s[i].bookingSeq;
                earliestRacIdx = i;
            }
        }

        if (earliestRacIdx != -1) {
            Book racPassenger = s[earliestRacIdx];
            racPassenger.currentStatus = "CNF";
            racPassenger.berthNo = berthNo;
            racPassenger.BerthType = seat.get(berthNo);
            arr[coach][berthNo] = 1;
            System.out.println("RAC passenger " + racPassenger.Name
                    + " upgraded to CNF (" + berthNo + "/" + racPassenger.BerthType + ") in Coach " + coach);
        }

        shiftWaitingList();
    }

    static void shiftWaitingList() {
        for (int coach = 1; coach <= coachCount; coach++) {
            int[] queueIdx = new int[count];
            int qLen = 0;
            for (int i = 0; i < count; i++) {
                if (s[i] != null
                        && s[i].coachNo == coach
                        && (s[i].currentStatus.startsWith("RAC") || s[i].currentStatus.startsWith("WL"))) {
                    queueIdx[qLen++] = i;
                }
            }

            for (int a = 1; a < qLen; a++) {
                int key = queueIdx[a];
                int keySeq = s[key].bookingSeq;
                int b = a - 1;
                while (b >= 0 && s[queueIdx[b]].bookingSeq > keySeq) {
                    queueIdx[b + 1] = queueIdx[b];
                    b--;
                }
                queueIdx[b + 1] = key;
            }

            int racAssigned = 0;
            int wlAssigned = 0;
            for (int k = 0; k < qLen; k++) {
                Book p = s[queueIdx[k]];
                if (racAssigned < racCapacity) {
                    racAssigned++;
                    p.currentStatus = "RAC" + racAssigned;
                } else if (wlAssigned < wlCapacity) {
                    wlAssigned++;
                    p.currentStatus = "WL" + wlAssigned;
                }
            }
        }
    }

    static void addCabins() {
        if (cabinsAdded) {
            System.out.println("Two cabins are already added!");
            return;
        }
        for (int b = 17; b <= 28; b += 3) {
            seat.put(b, "LB");
            seat.put(b + 1, "MB");
            seat.put(b + 2, "UB");
        }
        cap = 28;
        avlCapacity = 26;
        racCapacity = 8;
        wlCapacity = 4;
        totalCapacity = 38;

        for (int coach = 1; coach <= coachCount; coach++) {
            for (int i = 0; i < count; i++) {
                if (s[i] != null
                        && s[i].coachNo == coach
                        && (s[i].currentStatus.startsWith("RAC") || s[i].currentStatus.startsWith("WL"))) {
                    int berth = allocateBerth(coach);
                    if (berth != -1) {
                        s[i].currentStatus = "CNF";
                        s[i].berthNo = berth;
                        s[i].BerthType = seat.get(berth);
                        System.out.println(s[i].Name + " upgraded to CNF in Coach " + coach + ". Berth: " + berth);
                    }
                }
            }
        }
        cabinsAdded = true;
        System.out.println("Two new cabins added successfully!");
    }

    static void addNewCoach() {
        if (coachCount == 2) {
            System.out.println("New coach already added!");
            return;
        }
        coachCount = 2;
        System.out.println("New coach added successfully!");
        System.out.println("Coach 2 has the same berth configuration as Coach 1.");
    }

    static void displayAvailability() {
        for (int coach = 1; coach <= coachCount; coach++) {
            int available = 0;
            int occupied = 0;
            for (int i = 1; i <= cap; i++) {
                if (!seat.containsKey(i)) {
                    continue;
                }
                if (arr[coach][i] == 0 && !seat.get(i).equals("SL")) {
                    available++;
                } else if (arr[coach][i] == 1) {
                    occupied++;
                }
            }
            System.out.println("\nCoach " + coach);
            System.out.println("Available Berths: " + available);
            System.out.println("Occupied Berths: " + occupied);
        }
    }

    public static void main(String[] args) {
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
                    long pnr = generatePNR();
                    bookPassenger(pnr);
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