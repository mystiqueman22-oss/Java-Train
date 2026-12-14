
package com.railway.prajith;
import java.util.Date;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
@Entity
@Table(name="train")
public class UserDetails {
@Id
@Column(name="ID")
private int trainId;
@Column(name="COACH_COUNT")
private int coach_count;
@Column(name="CABINS_ADDED")
private boolean cabins_added;
@Column(name="BERTHS_PER_COACH")
private int berth_per_coach;
@Column(name="AVL_CAPACITY")
private int avl_capacity;
@Column(name="RAC_CAPACITY")
private int rac_capacity;
@Column(name="WL_CAPACITY")

private int wl_capacity;
public UserDetails() {}
public int getTrainId() {
	return trainId;
}
public void setTrainId(int trainId) {
	this.trainId = trainId;
}
public int getCoach_count() {
	return coach_count;
}
public void setCoach_count(int coach_count) {
	this.coach_count = coach_count;
}
public boolean isCabins_added() {
	return cabins_added;
}
public void setCabins_added(boolean cabins_added) {
	this.cabins_added = cabins_added;
}
public int getBerth_per_coach() {
	return berth_per_coach;
}
public void setBerth_per_coach(int berth_per_coach) {
	this.berth_per_coach = berth_per_coach;
}
public int getAvl_capacity() {
	return avl_capacity;
}
public void setAvl_capacity(int avl_capacity) {
	this.avl_capacity = avl_capacity;
}
public int getRac_capacity() {
	return rac_capacity;
}
public void setRac_capacity(int rac_capacity) {
	this.rac_capacity = rac_capacity;
}
public int getWl_capacity() {
	return wl_capacity;
}
public void setWl_capacity(int wl_capacity) {
	this.wl_capacity = wl_capacity;
}


}
