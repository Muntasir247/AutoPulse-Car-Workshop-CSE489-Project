package edu.ewubd.app084;

import android.content.Intent;

public class Donor {
    String ID, name, phone, email, location, grp;
    int type;

    public Donor(String ID, String name,String phone, String email, String location, String grp, Integer type){
        this.ID = ID;
        this.name = name;
        this.phone = phone;
        this.email = email;
        this.location = location;
        this.grp = grp;
        this.type = type;



    }
}
