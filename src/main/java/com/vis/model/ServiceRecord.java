package com.vis.model;

import javafx.beans.property.*;
import java.time.LocalDate;

public class ServiceRecord {

    private final IntegerProperty id;
    private final IntegerProperty vehicleId;
    private final StringProperty  registrationNumber;
    private final ObjectProperty<LocalDate> serviceDate;
    private final StringProperty  serviceType;
    private final StringProperty  description;
    private final DoubleProperty  cost;

    public ServiceRecord(int id, int vehicleId, String registrationNumber,
                         LocalDate serviceDate, String serviceType,
                         String description, double cost) {
        this.id                 = new SimpleIntegerProperty(id);
        this.vehicleId          = new SimpleIntegerProperty(vehicleId);
        this.registrationNumber = new SimpleStringProperty(registrationNumber);
        this.serviceDate        = new SimpleObjectProperty<>(serviceDate);
        this.serviceType        = new SimpleStringProperty(serviceType);
        this.description        = new SimpleStringProperty(description);
        this.cost               = new SimpleDoubleProperty(cost);
    }

    public IntegerProperty              idProperty()                 { return id;                 }
    public IntegerProperty              vehicleIdProperty()          { return vehicleId;          }
    public StringProperty               registrationNumberProperty() { return registrationNumber; }
    public ObjectProperty<LocalDate>    serviceDateProperty()        { return serviceDate;        }
    public StringProperty               serviceTypeProperty()        { return serviceType;        }
    public StringProperty               descriptionProperty()        { return description;        }
    public DoubleProperty               costProperty()               { return cost;               }

    public int       getId()                 { return id.get();                 }
    public int       getVehicleId()          { return vehicleId.get();          }
    public String    getRegistrationNumber() { return registrationNumber.get(); }
    public LocalDate getServiceDate()        { return serviceDate.get();        }
    public String    getServiceType()        { return serviceType.get();        }
    public String    getDescription()        { return description.get();        }
    public double    getCost()               { return cost.get();               }

    public void setServiceType(String v)  { serviceType.set(v);  }
    public void setDescription(String v)  { description.set(v);  }
    public void setCost(double v)         { cost.set(v);         }
}
