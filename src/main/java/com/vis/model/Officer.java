package com.vis.model;

import javafx.beans.property.*;

public class Officer extends Person {

    private String badgeNumber;
    private String precinct;

    public Officer(int id, String name, String phone, String email,
                   String badgeNumber, String precinct) {
        super(id, name, phone, email);
        this.badgeNumber = badgeNumber;
        this.precinct    = precinct;
    }

    @Override
    public String getRole() { return "Police Officer"; }

    @Override
    public String getSummary() {
        return "[Officer] " + name + " | Badge: " + badgeNumber + " | " + precinct;
    }


    public IntegerProperty idProperty()          { return new SimpleIntegerProperty(id);               }
    public StringProperty  nameProperty()        { return new SimpleStringProperty(name);              }
    public StringProperty  badgeNumberProperty() { return new SimpleStringProperty(badgeNumber);       }
    public StringProperty  precinctProperty()    { return new SimpleStringProperty(precinct);          }

    public String getBadgeNumber() { return badgeNumber; }
    public String getPrecinct()    { return precinct;    }
}
