package model;

public class Admin extends User {
    public Admin() {
        setRole(UserRole.ADMIN);
    }

    public Admin(int id, String username, String passwordHash) {
        super(id, username, passwordHash, UserRole.ADMIN);
    }

    @Override
    public String getDisplayName() {
        return "Administrator: " + getUsername();
    }
}
