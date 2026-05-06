package com.vis.model;

import javafx.beans.property.*;


public class Customer extends Person {

    private final StringProperty address;

    public Customer(int id, String name, String address, String phone, String email) {
        super(id, name, phone, email);
        this.address = new SimpleStringProperty(address);
    }

    @Override
    public String getRole() { return "Customer"; }


    public StringProperty  nameProperty()    { return new SimpleStringProperty(name);    }
    public IntegerProperty idProperty()      { return new SimpleIntegerProperty(id);     }
    public StringProperty  phoneProperty()   { return new SimpleStringProperty(phone);   }
    public StringProperty  emailProperty()   { return new SimpleStringProperty(email);   }
    public StringProperty  addressProperty() { return address;                            }
    public String          getAddress()      { return address.get();                     }
    public void            setAddress(String a) { address.set(a);                        }
}
