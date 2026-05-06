package com.vis.model;

import javafx.beans.property.*;

public class Vehicle {

    private final IntegerProperty id;
    private final StringProperty  registrationNumber;
    private final StringProperty  make;
    private final StringProperty  model;
    private final IntegerProperty year;
    private final IntegerProperty ownerId;
    private final StringProperty  ownerName;
    private final StringProperty  status;

    public Vehicle(int id, String registrationNumber, String make,
                   String model, int year, int ownerId, String ownerName, String status) {
        this.id                 = new SimpleIntegerProperty(id);
        this.registrationNumber = new SimpleStringProperty(registrationNumber);
        this.make               = new SimpleStringProperty(make);
        this.model              = new SimpleStringProperty(model);
        this.year               = new SimpleIntegerProperty(year);
        this.ownerId            = new SimpleIntegerProperty(ownerId);
        this.ownerName          = new SimpleStringProperty(ownerName);
        this.status             = new SimpleStringProperty(status);
    }

    public IntegerProperty idProperty()                 { return id;                 }
    public StringProperty  registrationNumberProperty() { return registrationNumber; }
    public StringProperty  makeProperty()               { return make;               }
    public StringProperty  modelProperty()              { return model;              }
    public IntegerProperty yearProperty()               { return year;               }
    public IntegerProperty ownerIdProperty()            { return ownerId;            }
    public StringProperty  ownerNameProperty()          { return ownerName;          }
    public StringProperty  statusProperty()             { return status;             }


    public int    getId()                 { return id.get();                 }
    public String getRegistrationNumber() { return registrationNumber.get(); }
    public String getMake()               { return make.get();               }
    public String getModel()              { return model.get();              }
    public int    getYear()               { return year.get();               }
    public int    getOwnerId()            { return ownerId.get();            }
    public String getOwnerName()          { return ownerName.get();          }
    public String getStatus()             { return status.get();             }


    public void setRegistrationNumber(String v) { registrationNumber.set(v); }
    public void setMake(String v)               { make.set(v);               }
    public void setModel(String v)              { model.set(v);              }
    public void setYear(int v)                  { year.set(v);               }
    public void setStatus(String v)             { status.set(v);             }

    @Override
    public String toString() {
        return registrationNumber.get() + " — " + year.get() + " " + make.get() + " " + model.get();
    }
}
