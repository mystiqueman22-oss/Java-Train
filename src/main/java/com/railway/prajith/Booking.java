
package com.railway.prajith;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.ForeignKey;
@Entity
@Table(name="Bookings")
public class Booking {
@Id
@GeneratedValue(strategy=GenerationType.IDENTITY)
@Column(name="booking_seq")
private int Booking_seq;
@Column(name="PNR")
private long pnr;
@Column(name="PASSENGER_NAME")
private String PASSENGER_NAME ;
@Column(name="age")
private int age;
@Column(name="TRAVELLING_WITH_KID")
private boolean travelling_with_kid;
@ManyToOne
@JoinColumn(
		name="berth_id",
		referencedColumnName="id",
		nullable=true,
		foreignKey=@ForeignKey(name="fk_booking_berth")
)
private CoachBerth coachBerth;
@Column(name="BERTH_TYPE")
private String berth_type;
@Column(name="BOOKING_STATUS")
private String booking_status;
@Column(name="CURRENT_STATUS")
private String current_status;
public Booking() {}
public int getBooking_seq() {
	return Booking_seq;
}
public void setBooking_seq(int booking_seq) {
	Booking_seq = booking_seq;
}

public long getPnr() {
	return pnr;
}
public void setPnr(long pnr) {
	this.pnr = pnr;
}
public CoachBerth getCoachBerth() {
	return coachBerth;
}
public void setCoachBerth(CoachBerth coachBerth) {
	this.coachBerth = coachBerth;
}
public String getPASSENGER_NAME() {
	return PASSENGER_NAME;
}
public void setPASSENGER_NAME(String pASSENGER_NAME) {
	PASSENGER_NAME = pASSENGER_NAME;
}
public int getAge() {
	return age;
}
public void setAge(int age) {
	this.age = age;
}
public boolean isTravelling_with_kid() {
	return travelling_with_kid;
}
public void setTravelling_with_kid(boolean travelling_with_kid) {
	this.travelling_with_kid = travelling_with_kid;
}
public String getBerth_type() {
	return berth_type;
}
public void setBerth_type(String berth_type) {
	this.berth_type = berth_type;
}
public String getBooking_status() {
	return booking_status;
}
public void setBooking_status(String booking_status) {
	this.booking_status = booking_status;
}
public String getCurrent_status() {
	return current_status;
}
public void setCurrent_status(String current_status) {
	this.current_status = current_status;
}


}