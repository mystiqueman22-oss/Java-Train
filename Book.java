package Tra;

public class Book {
    long PNR;
    Integer berthNo; 
    int age;
    int bookingSeq;
    String BookingStatus;
    String currentStatus;
    String BerthType;
    String Name;
    boolean travellingWithKid;
    Integer coachNo;

    public Book() {
        berthNo = null;
        coachNo = 1;
        BerthType = "Not Allocated";
    }
}