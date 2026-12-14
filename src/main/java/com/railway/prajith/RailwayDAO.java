package com.railway.prajith;

import java.util.List;
import org.hibernate.Session;
import jakarta.persistence.LockModeType;

public class RailwayDAO {

    public UserDetails getTrainConfig(Session session, int trainId, boolean lock) {
        if (lock) {
            return session.find(UserDetails.class, trainId, LockModeType.PESSIMISTIC_WRITE);
        }
        return session.get(UserDetails.class, trainId);
    }

    public void saveTrainConfig(Session session, UserDetails train) {
        session.persist(train);
    }

    public void updateTrainConfig(Session session, UserDetails train) {
        session.merge(train);
    }

    public void saveBerth(Session session, CoachBerth berth) {
        session.persist(berth);
    }

    public void updateBerth(Session session, CoachBerth berth) {
        session.merge(berth);
    }

    public CoachBerth findFreeBerthByPreference(Session session, int coach, String pref) {
        List<CoachBerth> list = session.createQuery(
                "FROM CoachBerth cb WHERE cb.coach_no = :c AND cb.berth_type = :pref AND cb.is_occupied = false ORDER BY cb.berth_no ASC",
                CoachBerth.class)
                .setParameter("c", coach)
                .setParameter("pref", pref.toUpperCase())
                .setMaxResults(1)
                .list();
        return list.isEmpty() ? null : list.get(0);
    }

    public CoachBerth findNearbyFreeBerth(Session session, int coach, int afterBerthNo) {
        List<CoachBerth> list = session.createQuery(
                "FROM CoachBerth cb WHERE cb.coach_no = :c AND cb.berth_no > :prev AND cb.is_occupied = false AND cb.berth_type != 'SL' ORDER BY cb.berth_no ASC",
                CoachBerth.class)
                .setParameter("c", coach)
                .setParameter("prev", afterBerthNo)
                .setMaxResults(1)
                .list();
        return list.isEmpty() ? null : list.get(0);
    }

    public CoachBerth findAnyFreeBerth(Session session, int coach) {
        List<CoachBerth> list = session.createQuery(
                "FROM CoachBerth cb WHERE cb.coach_no = :c AND cb.is_occupied = false AND cb.berth_type != 'SL' ORDER BY cb.berth_no ASC",
                CoachBerth.class)
                .setParameter("c", coach)
                .setMaxResults(1)
                .list();
        return list.isEmpty() ? null : list.get(0);
    }

    public long countAvailableBerths(Session session, int coach) {
        return session.createQuery(
                "SELECT COUNT(cb) FROM CoachBerth cb WHERE cb.coach_no = :c AND cb.is_occupied = false AND cb.berth_type != 'SL'",
                Long.class)
                .setParameter("c", coach)
                .uniqueResult();
    }

    public long countOccupiedBerths(Session session, int coach) {
        return session.createQuery(
                "SELECT COUNT(cb) FROM CoachBerth cb WHERE cb.coach_no = :c AND cb.is_occupied = true",
                Long.class)
                .setParameter("c", coach)
                .uniqueResult();
    }

    public void saveBooking(Session session, Booking booking) {
        session.persist(booking);
    }

    public void updateBooking(Session session, Booking booking) {
        session.merge(booking);
    }

    public void deleteBooking(Session session, Booking booking) {
        session.remove(booking);
    }

    public long countTotalBookings(Session session) {
        return session.createQuery("SELECT COUNT(b) FROM Booking b", Long.class).uniqueResult();
    }

    public long countConfirmedInCoach(Session session, int coach) {
        return session.createQuery(
                "SELECT COUNT(b) FROM Booking b WHERE b.coachBerth.coach_no = :c AND (b.current_status = 'CNF' OR b.current_status = 'AVL')",
                Long.class)
                .setParameter("c", coach)
                .uniqueResult();
    }

    public long countByStatusPrefix(Session session, String prefix) {
        return session.createQuery(
                "SELECT COUNT(b) FROM Booking b WHERE b.current_status LIKE :prefix",
                Long.class)
                .setParameter("prefix", prefix + "%")
                .uniqueResult();
    }

    public List<Booking> findBookingsByPnr(Session session, long pnr) {
        return session.createQuery(
                "FROM Booking b LEFT JOIN FETCH b.coachBerth WHERE b.pnr = :pnr ORDER BY b.Booking_seq ASC",
                Booking.class)
                .setParameter("pnr", pnr)
                .list();
    }

    public Booking findFirstRacBooking(Session session) {
        List<Booking> list = session.createQuery(
                "FROM Booking b WHERE b.current_status LIKE 'RAC%' ORDER BY b.Booking_seq ASC",
                Booking.class)
                .setMaxResults(1)
                .list();
        return list.isEmpty() ? null : list.get(0);
    }

    public List<Booking> findRacAndWlQueue(Session session) {
        return session.createQuery(
                "FROM Booking b WHERE b.current_status LIKE 'RAC%' OR b.current_status LIKE 'WL%' ORDER BY b.Booking_seq ASC",
                Booking.class)
                .list();
    }
}
