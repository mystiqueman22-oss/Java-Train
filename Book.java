package Tra;

class Book {
    long PNR;
    int berthNo;
    int age;
    int bookingSeq;
    String BookingStatus;
    String currentStatus;
    String BerthType;
    String Name;
    boolean travellingWithKid;
    int coachNo;
    Book() {
        berthNo = -1;
        coachNo = 1;
        BerthType = "Not Allocated";
    }
    int bookticket(int ticketbooked, Book s1) {
        s1.BookingStatus = Train.getNextStatus(ticketbooked, s1.coachNo);
        s1.currentStatus = s1.BookingStatus;
        return ticketbooked;
    }
}