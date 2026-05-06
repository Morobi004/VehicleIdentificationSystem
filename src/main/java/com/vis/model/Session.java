package com.vis.model;


public class Session {
    private static Session instance;
    private User currentUser;

    private Session() {}

    public static Session getInstance() {
        if (instance == null) instance = new Session();
        return instance;
    }

    public void login(User user)  { this.currentUser = user; }
    public void logout()          { this.currentUser = null; }
    public User getCurrentUser()  { return currentUser;      }
    public boolean isLoggedIn()   { return currentUser != null; }

    public boolean isAdmin()       { return hasRole("ADMIN");       }
    public boolean isOfficer()     { return hasRole("OFFICER");     }
    public boolean isTechnician()  { return hasRole("TECHNICIAN");  }
    public boolean isReceptionist(){ return hasRole("RECEPTIONIST");}

    private boolean hasRole(String role) {
        return currentUser != null && currentUser.getRole().equalsIgnoreCase(role);
    }

    /** ADMIN and RECEPTIONIST can access Vehicles & Customers */
    public boolean canAccessVehicles()   { return isAdmin() || isReceptionist(); }
    public boolean canAccessCustomers()  { return isAdmin() || isReceptionist(); }
    /** ADMIN and TECHNICIAN can access Workshop */
    public boolean canAccessWorkshop()   { return isAdmin() || isTechnician();   }
    /** ADMIN and OFFICER can access Police Reports */
    public boolean canAccessPolice()     { return isAdmin() || isOfficer();      }
}
