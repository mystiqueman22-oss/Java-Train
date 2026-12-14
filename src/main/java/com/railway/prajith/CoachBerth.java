
package com.railway.prajith;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.UniqueConstraint;
@Entity
@Table(name="coach_berths",
uniqueConstraints = @UniqueConstraint(name = "uk_coach_berth", columnNames = {"coach_no", "berth_no"}))
public class CoachBerth {
@Id
@GeneratedValue(strategy=GenerationType.IDENTITY)
@Column(name="ID")
private int id;
@Column(name="COACH_NO")
private int coach_no;
@Column(name="BERTH_NO")
private int berth_no;
@Column(name="BERTH_TYPE")
private String berth_type;
public int getId() {
	return id;
}
public void setId(int id) {
	this.id = id;
}
@Column(name="is_occupied")
private boolean is_occupied;
public CoachBerth() {}
public int getCoach_no() {
	return coach_no;
}
public void setCoach_no(int coach_no) {
	this.coach_no = coach_no;
}
public int getBerth_no() {
	return berth_no;
}
public void setBerth_no(int berth_no) {
	this.berth_no = berth_no;
}
public String getBerth_type() {
	return berth_type;
}
public void setBerth_type(String berth_type) {
	this.berth_type = berth_type;
}
public boolean isIs_occupied() {
	return is_occupied;
}
public void setIs_occupied(boolean is_occupied) {
	this.is_occupied = is_occupied;
}


}