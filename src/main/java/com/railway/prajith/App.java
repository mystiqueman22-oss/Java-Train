package com.railway.prajith;

import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;
import org.hibernate.SessionFactory;
import org.hibernate.cfg.Configuration;

public class App {
    private static final Scanner sc = new Scanner(System.in);

    public static void main(String[] args) {
        SessionFactory factory = new Configuration()
                .configure("hibernate.cfg.xml")
                .buildSessionFactory();

        RailwayService service = new RailwayService(factory);
        service.initializeDatabase();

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
                    handleSingleBooking(service, service.generatePNR());
                    break;
                case 2:
                    System.out.println("Enter your PNR number:");
                    service.checkPNR(sc.nextLong());
                    sc.nextLine();
                    break;
                case 3:
                    handleGroupBooking(service);
                    break;
                case 4:
                    System.out.println("Enter your PNR number:");
                    service.getCurrentStatus(sc.nextLong());
                    sc.nextLine();
                    break;
                case 5:
                    handleCancellation(service);
                    break;
                case 6:
                    service.addCabins();
                    break;
                case 7:
                    service.addNewCoach();
                    break;
                case 8:
                    service.displayAvailability();
                    break;
                case 9:
                    System.out.println("Thank you for using ZOHO Railways!");
                    sc.close();
                    factory.close();
                    return;
                default:
                    System.out.println("Invalid choice");
            }
        }
    }

    private static void handleSingleBooking(RailwayService service, long pnr) {
        System.out.println("Enter passenger name:");
        String name = sc.nextLine().trim();
        if (name.isEmpty()) name = sc.nextLine().trim();

        System.out.println("Enter passenger age:");
        int age = sc.nextInt();
        sc.nextLine();

        if (age < 5) {
            System.out.println("No ticket is issued for infants below 5 years of age.");
            return;
        }

        System.out.println("Are you travelling with a kid? 1.Yes 0.No");
        boolean withKid = (sc.nextInt() == 1);
        sc.nextLine();

        String preference = "";
        if (age <= 60 && !withKid) {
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
                if (!service.isPreferredBerthAvailable(preference)) {
                    System.out.println("Preferred berth (" + preference + ") is not available. Allot another available berth? 1.Yes 0.No");
                    if (sc.nextInt() != 1) {
                        sc.nextLine();
                        System.out.println("Booking cancelled by user.");
                        return;
                    }
                    sc.nextLine();
                    preference = "";
                }
            }
        }

        service.bookPassenger(pnr, name, age, withKid, preference);
    }

    private static void handleGroupBooking(RailwayService service) {
        service.resetGroupTracking();
        System.out.println("Enter number of passengers:");
        int num = sc.nextInt();
        sc.nextLine();

        if (!service.canAccommodateGroup(num)) {
            System.out.println("Invalid passenger count or insufficient seats");
            return;
        }

        long pnr = service.generatePNR();
        System.out.println("Your Group PNR is: " + pnr);
        for (int i = 0; i < num; i++) {
            System.out.println("Enter details for passenger " + (i + 1));
            handleSingleBooking(service, pnr);
        }
        service.resetGroupTracking();
    }

    private static void handleCancellation(RailwayService service) {
        System.out.println("Enter your PNR number:");
        long pnr = sc.nextLong();
        sc.nextLine();

        List<Booking> matches = service.getBookingsByPnr(pnr);
        if (matches.isEmpty()) {
            System.out.println("Invalid PNR number");
            return;
        }

        service.checkPNR(pnr);
        System.out.println("Enter number of passengers to cancel:");
        int count = sc.nextInt();
        sc.nextLine();

        if (count <= 0 || count > matches.size()) {
            System.out.println("Invalid serial count");
            return;
        }

        List<Integer> serials = new ArrayList<>();
        for (int c = 0; c < count; c++) {
            System.out.println("Enter serial number (1 to " + matches.size() + "):");
            serials.add(sc.nextInt());
            sc.nextLine();
        }

        service.cancelBookingsBySerials(pnr, serials);
    }
}
