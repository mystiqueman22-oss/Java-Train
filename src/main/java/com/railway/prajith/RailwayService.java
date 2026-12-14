package com.railway.prajith;

import java.util.List;
import java.util.Random;
import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.hibernate.Transaction;

public class RailwayService {

    private final SessionFactory sessionFactory;
    private final RailwayDAO dao;
    private final Random random = new Random();

    private int previousSeat = -1;
    private int previousCoach = -1;

    public RailwayService(SessionFactory sessionFactory) {
        this.sessionFactory = sessionFactory;
        this.dao = new RailwayDAO();
    }

    public long generatePNR() {
        return random.nextLong(1_000_000_000L, 10_000_000_000L);
    }
    public void resetGroupTracking() {
        this.previousSeat = -1;
        this.previousCoach = -1;
    }
    public void initializeDatabase() {
        try (Session session = sessionFactory.openSession()) {
            Transaction tx = session.beginTransaction();
            if (dao.getTrainConfig(session, 1, false) == null) {
                UserDetails train = buildDefaultTrainConfig();
                dao.saveTrainConfig(session, train);
                createBerthsForCoach(session, 1, false);
            }
            tx.commit();
        } catch (Exception e) {
            System.out.println("DB Initialization Error: " + e.getMessage());
        }
    }

    private UserDetails buildDefaultTrainConfig() {
        UserDetails train = new UserDetails();
        train.setTrainId(1);
        train.setCoach_count(1);
        train.setCabins_added(false);
        train.setBerth_per_coach(16);
        train.setAvl_capacity(14);
        train.setRac_capacity(4);
        train.setWl_capacity(2);
        return train;
    }

    private void createBerthsForCoach(Session session, int coachNo, boolean cabinsAdded) {
        String[] baseTypes = {
            "LB", "MB", "UB", "LB", "MB", "UB", "SL", "SU",
            "LB", "MB", "UB", "LB", "MB", "UB", "SL", "SU"
        };
        for (int i = 1; i <= 16; i++) {
            dao.saveBerth(session, createBerthEntity(coachNo, i, baseTypes[i - 1]));
        }
        if (cabinsAdded) {
            addExtraCabinBerths(session, coachNo);
        }
    }

    private void addExtraCabinBerths(Session session, int coachNo) {
        String[] extraTypes = {"LB", "MB", "UB"};
        for (int b = 17; b <= 28; b++) {
            dao.saveBerth(session, createBerthEntity(coachNo, b, extraTypes[(b - 17) % 3]));
        }
    }

    private CoachBerth createBerthEntity(int coachNo, int berthNo, String type) {
        CoachBerth cb = new CoachBerth();
        cb.setCoach_no(coachNo);
        cb.setBerth_no(berthNo);
        cb.setBerth_type(type);
        cb.setIs_occupied(false);
        return cb;
    }

    public boolean canAccommodateGroup(int passengerCount) {
        if (passengerCount <= 0) return false;
        try (Session session = sessionFactory.openSession()) {
            UserDetails train = dao.getTrainConfig(session, 1, false);
            int maxCap = (train.getAvl_capacity() + train.getRac_capacity() + train.getWl_capacity()) * train.getCoach_count();
            long booked = dao.countTotalBookings(session);
            return (booked + passengerCount) <= maxCap;
        }
    }

    public boolean isPreferredBerthAvailable(String preference) {
        if (preference == null || preference.isEmpty()) return true;
        try (Session session = sessionFactory.openSession()) {
            UserDetails train = dao.getTrainConfig(session, 1, false);
            int coach = findCoachWithAvailableSeats(session, train.getCoach_count(), train.getAvl_capacity());
            if (coach == -1) return false;
            return dao.findFreeBerthByPreference(session, coach, preference) != null;
        }
    }

    public void bookPassenger(long pnr, String name, int age, boolean withKid, String preference) {
        if (age < 5) {
            System.out.println("No ticket is issued for infants below 5 years of age.");
            return;
        }

        String effectivePref = resolveEffectivePreference(age, withKid, preference);

        Transaction tx = null;
        try (Session session = sessionFactory.openSession()) {
            tx = session.beginTransaction();

            UserDetails train = dao.getTrainConfig(session, 1, true);
            int coachCount = train.getCoach_count();
            int avlCap = train.getAvl_capacity();

            int selectedCoach = findCoachWithAvailableSeats(session, coachCount, avlCap);

            if (selectedCoach != -1) {
                CoachBerth allotted = selectBestBerth(session, selectedCoach, effectivePref);
                if (allotted == null) {
                    System.out.println("No confirmed berth available");
                    tx.rollback();
                    return;
                }

                allotted.setIs_occupied(true);
                dao.updateBerth(session, allotted);

                previousSeat = allotted.getBerth_no();
                previousCoach = selectedCoach;

                Booking booking = buildBookingEntity(pnr, name, age, withKid, allotted, allotted.getBerth_type(), "CNF");
                dao.saveBooking(session, booking);
                tx.commit();

                System.out.println("Coach Number: " + selectedCoach);
                System.out.println("Seat Number: " + allotted.getBerth_no());
                System.out.println("Berth Type: " + allotted.getBerth_type());
                System.out.println("Booking successful!");
                System.out.println("PNR Number: " + pnr);
                System.out.println("Booking Status: CNF");
                return;
            }

            long currentRac = dao.countByStatusPrefix(session, "RAC");
            long currentWl = dao.countByStatusPrefix(session, "WL");
            int totalRacCap = train.getRac_capacity() * coachCount;
            int totalWlCap = train.getWl_capacity() * coachCount;

            String queuedStatus;
            if (currentRac < totalRacCap) {
                queuedStatus = "RAC" + (currentRac + 1);
            } else if (currentWl < totalWlCap) {
                queuedStatus = "WL" + (currentWl + 1);
            } else {
                System.out.println("All coaches are full");
                tx.rollback();
                return;
            }

            Booking booking = buildBookingEntity(pnr, name, age, withKid, null, "Not Allocated", queuedStatus);
            dao.saveBooking(session, booking);
            tx.commit();

            System.out.println("Booking successful!");
            System.out.println("PNR Number: " + pnr);
            System.out.println("Booking Status: " + queuedStatus);

        } catch (Exception e) {
            if (tx != null) tx.rollback();
            System.out.println("Booking Error: " + e.getMessage());
        }
    }

    private String resolveEffectivePreference(int age, boolean withKid, String preference) {
        if (age > 60 || withKid) {
            return "LB";
        }
        return (preference == null) ? "" : preference.trim().toUpperCase();
    }

    private int findCoachWithAvailableSeats(Session session, int coachCount, int avlCap) {
        if (previousCoach != -1 && dao.countConfirmedInCoach(session, previousCoach) < avlCap) {
            return previousCoach;
        }
        for (int c = 1; c <= coachCount; c++) {
            if (dao.countConfirmedInCoach(session, c) < avlCap) {
                return c;
            }
        }
        return -1;
    }
    private CoachBerth selectBestBerth(Session session, int coach, String preference) {
        CoachBerth allotted = null;
        if (!preference.isEmpty()) {
            allotted = dao.findFreeBerthByPreference(session, coach, preference);
        }
        if (allotted == null && previousSeat != -1 && previousCoach == coach) {
            allotted = dao.findNearbyFreeBerth(session, coach, previousSeat);
        }
        if (allotted == null) {
            allotted = dao.findAnyFreeBerth(session, coach);
        }
        return allotted;
    }
    private Booking buildBookingEntity(long pnr, String name, int age, boolean withKid,
                                       CoachBerth berth, String berthType, String status) {
        Booking b = new Booking();
        b.setPnr(pnr);
        b.setPASSENGER_NAME(name);
        b.setAge(age);
        b.setTravelling_with_kid(withKid);
        b.setCoachBerth(berth);
        b.setBerth_type(berthType);
        b.setBooking_status(status);
        b.setCurrent_status(status);
        return b;
    }


    public List<Booking> getBookingsByPnr(long pnr) {
        try (Session session = sessionFactory.openSession()) {
            return dao.findBookingsByPnr(session, pnr);
        }
    }

    public void checkPNR(long pnr) {
        List<Booking> list = getBookingsByPnr(pnr);
        if (list.isEmpty()) {
            System.out.println("Invalid PNR number");
            return;
        }
        System.out.println("PNR - " + pnr);
        System.out.println("S No.\tName\tAge\tBooking status\tCurrent Status\tCoach\tBerth");
        int serial = 1;
        for (Booking b : list) {
            String coach = (b.getCoachBerth() != null)
                    ? String.valueOf(b.getCoachBerth().getCoach_no())
                    : "--";
            String berth = (b.getCoachBerth() != null)
                    ? (b.getCoachBerth().getBerth_no() + "/" + b.getBerth_type())
                    : "--";
            System.out.printf("%d\t%s\t%d\t%s\t\t%s\t\t%s\t%s%n",
                    serial++, b.getPASSENGER_NAME(), b.getAge(),
                    b.getBooking_status(), b.getCurrent_status(), coach, berth);
        }
    }

    public void getCurrentStatus(long pnr) {
        List<Booking> list = getBookingsByPnr(pnr);
        if (list.isEmpty()) {
            System.out.println("PNR not found");
            return;
        }
        for (Booking b : list) {
            int coachNo = (b.getCoachBerth() != null) ? b.getCoachBerth().getCoach_no() : -1;
            int berthNo = (b.getCoachBerth() != null) ? b.getCoachBerth().getBerth_no() : -1;
            System.out.println("Passenger: " + b.getPASSENGER_NAME());
            System.out.println("Coach Number: " + coachNo);
            System.out.println("Current Status: " + b.getCurrent_status());
            System.out.println("Berth Number: " + berthNo);
            System.out.println("-------------------------");
        }
    }

    public void displayAvailability() {
        try (Session session = sessionFactory.openSession()) {
            UserDetails train = dao.getTrainConfig(session, 1, false);
            for (int c = 1; c <= train.getCoach_count(); c++) {
                System.out.println("\nCoach " + c);
                System.out.println("Available Berths: " + dao.countAvailableBerths(session, c));
                System.out.println("Occupied Berths: " + dao.countOccupiedBerths(session, c));
            }
        }
    }

    // =========================================================
    // PART 2B: CANCELLATION & FIFO UPGRADES
    // =========================================================

    public void cancelBookingsBySerials(long pnr, List<Integer> serialNumbers) {
        Transaction tx = null;
        try (Session session = sessionFactory.openSession()) {
            tx = session.beginTransaction();

            UserDetails train = dao.getTrainConfig(session, 1, true);
            List<Booking> matches = dao.findBookingsByPnr(session, pnr);

            if (matches.isEmpty()) {
                System.out.println("Invalid PNR number");
                tx.rollback();
                return;
            }

            java.util.Set<Integer> cancelledSeqs = new java.util.HashSet<>();

            for (int serial : serialNumbers) {
                if (serial < 1 || serial > matches.size()) {
                    System.out.println("Skipping invalid serial: " + serial);
                    continue;
                }
                Booking target = matches.get(serial - 1);
                if (cancelledSeqs.contains(target.getBooking_seq())) {
                    System.out.println("Serial " + serial + " already cancelled");
                    continue;
                }
                cancelledSeqs.add(target.getBooking_seq());

                boolean heldBerth = "CNF".equals(target.getCurrent_status()) || "AVL".equals(target.getCurrent_status());
                CoachBerth freedBerth = target.getCoachBerth();

                System.out.println("Ticket cancelled for " + target.getPASSENGER_NAME());
                dao.deleteBooking(session, target);

                if (heldBerth && freedBerth != null) {
                    releaseAndUpgradeBerth(session, freedBerth);
                }
            }

            shiftWaitingList(session, train);
            tx.commit();
            System.out.println("Cancellation process completed and database updated.");
        } catch (Exception e) {
            if (tx != null) tx.rollback();
            System.out.println("Cancellation Error: " + e.getMessage());
        }
    }

    private void releaseAndUpgradeBerth(Session session, CoachBerth freedBerth) {
        freedBerth.setIs_occupied(false);
        dao.updateBerth(session, freedBerth);

        Booking racPassenger = dao.findFirstRacBooking(session);
        if (racPassenger != null) {
            freedBerth.setIs_occupied(true);
            dao.updateBerth(session, freedBerth);

            racPassenger.setCurrent_status("CNF");
            racPassenger.setCoachBerth(freedBerth);
            racPassenger.setBerth_type(freedBerth.getBerth_type());
            dao.updateBooking(session, racPassenger);

            System.out.println("RAC passenger " + racPassenger.getPASSENGER_NAME()
                    + " upgraded to CNF (" + freedBerth.getBerth_no() + "/" + freedBerth.getBerth_type()
                    + ") in Coach " + freedBerth.getCoach_no());
        }
    }

    private void shiftWaitingList(Session session, UserDetails train) {
        List<Booking> queue = dao.findRacAndWlQueue(session);
        int totalRacCap = train.getRac_capacity() * train.getCoach_count();
        int totalWlCap = train.getWl_capacity() * train.getCoach_count();
        int racAssigned = 0, wlAssigned = 0;

        for (Booking b : queue) {
            if (racAssigned < totalRacCap) {
                racAssigned++;
                b.setCurrent_status("RAC" + racAssigned);
                dao.updateBooking(session, b);
            } else if (wlAssigned < totalWlCap) {
                wlAssigned++;
                b.setCurrent_status("WL" + wlAssigned);
                dao.updateBooking(session, b);
            }
        }
    }

    // =========================================================
    // PART 2C: ADD CABINS & ADD NEW COACH
    // =========================================================

    public void addCabins() {
        Transaction tx = null;
        try (Session session = sessionFactory.openSession()) {
            tx = session.beginTransaction();

            UserDetails train = dao.getTrainConfig(session, 1, true);
            if (train.isCabins_added()) {
                System.out.println("Two cabins are already added!");
                tx.rollback();
                return;
            }

            for (int c = 1; c <= train.getCoach_count(); c++) {
                addExtraCabinBerths(session, c);
            }

            train.setCabins_added(true);
            train.setBerth_per_coach(28);
            train.setAvl_capacity(26);
            train.setRac_capacity(8);
            train.setWl_capacity(4);
            dao.updateTrainConfig(session, train);
            session.flush();

            upgradeQueuedPassengersAfterCabins(session, train.getCoach_count());
            shiftWaitingList(session, train);

            tx.commit();
            System.out.println("Two new cabins added successfully!");
        } catch (Exception e) {
            if (tx != null) tx.rollback();
            System.out.println("Add Cabins Error: " + e.getMessage());
        }
    }

    private void upgradeQueuedPassengersAfterCabins(Session session, int coachCount) {
        List<Booking> queue = dao.findRacAndWlQueue(session);
        for (Booking b : queue) {
            for (int c = 1; c <= coachCount; c++) {
                CoachBerth berth = dao.findAnyFreeBerth(session, c);
                if (berth != null) {
                    berth.setIs_occupied(true);
                    dao.updateBerth(session, berth);

                    b.setCurrent_status("CNF");
                    b.setCoachBerth(berth);
                    b.setBerth_type(berth.getBerth_type());
                    dao.updateBooking(session, b);

                    System.out.println(b.getPASSENGER_NAME() + " upgraded to CNF in Coach " + c + ". Berth: " + berth.getBerth_no());
                    break;
                }
            }
        }
    }

    public void addNewCoach() {
        Transaction tx = null;
        try (Session session = sessionFactory.openSession()) {
            tx = session.beginTransaction();

            UserDetails train = dao.getTrainConfig(session, 1, true);
            if (train.getCoach_count() >= 2) {
                System.out.println("New coach already added!");
                tx.rollback();
                return;
            }

            boolean cabinsAdded = train.isCabins_added();
            train.setCoach_count(2);
            dao.updateTrainConfig(session, train);

            createBerthsForCoach(session, 2, cabinsAdded);

            tx.commit();
            System.out.println("New coach added successfully!");
            System.out.println("Coach 2 has the same berth configuration as Coach 1.");
        } catch (Exception e) {
            if (tx != null) tx.rollback();
            System.out.println("Add Coach Error: " + e.getMessage());
        }
    }
}

    

