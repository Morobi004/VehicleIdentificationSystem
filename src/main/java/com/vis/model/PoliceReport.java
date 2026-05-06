package com.vis.model;

import javafx.beans.property.*;
import java.time.LocalDate;

public class PoliceReport {

    private final IntegerProperty              id;
    private final IntegerProperty              vehicleId;
    private final StringProperty               registrationNumber;
    private final ObjectProperty<LocalDate>    reportDate;
    private final StringProperty               reportType;
    private final StringProperty               description;
    private final StringProperty               officerName;
    private final StringProperty               status;

    public PoliceReport(int id, int vehicleId, String registrationNumber,
                        LocalDate reportDate, String reportType,
                        String description, String officerName, String status) {
        this.id                 = new SimpleIntegerProperty(id);
        this.vehicleId          = new SimpleIntegerProperty(vehicleId);
        this.registrationNumber = new SimpleStringProperty(registrationNumber);
        this.reportDate         = new SimpleObjectProperty<>(reportDate);
        this.reportType         = new SimpleStringProperty(reportType);
        this.description        = new SimpleStringProperty(description);
        this.officerName        = new SimpleStringProperty(officerName);
        this.status             = new SimpleStringProperty(status);
    }

    public IntegerProperty           idProperty()                 { return id;                 }
    public IntegerProperty           vehicleIdProperty()          { return vehicleId;          }
    public StringProperty            registrationNumberProperty() { return registrationNumber; }
    public ObjectProperty<LocalDate> reportDateProperty()         { return reportDate;         }
    public StringProperty            reportTypeProperty()         { return reportType;         }
    public StringProperty            descriptionProperty()        { return description;        }
    public StringProperty            officerNameProperty()        { return officerName;        }
    public StringProperty            statusProperty()             { return status;             }

    public int       getId()                 { return id.get();                 }
    public int       getVehicleId()          { return vehicleId.get();          }
    public String    getRegistrationNumber() { return registrationNumber.get(); }
    public LocalDate getReportDate()         { return reportDate.get();         }
    public String    getReportType()         { return reportType.get();         }
    public String    getDescription()        { return description.get();        }
    public String    getOfficerName()        { return officerName.get();        }
    public String    getStatus()             { return status.get();             }

    public void setReportType(String v)   { reportType.set(v);   }
    public void setDescription(String v)  { description.set(v);  }
    public void setOfficerName(String v)  { officerName.set(v);  }
    public void setStatus(String v)       { status.set(v);       }
}
