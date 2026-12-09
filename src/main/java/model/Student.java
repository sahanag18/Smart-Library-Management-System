package model;

import util.ValidationUtil;

public class Student extends User {
    private int userId;
    private String fullName;
    private String email;
    private String phone;
    private String department;
    private boolean eligible;

    public Student() {
        setRole(UserRole.STUDENT);
    }

    public Student(int id, int userId, String fullName, String email,
                   String phone, String department, boolean eligible) {
        this.userId = userId;
        this.fullName = fullName;
        this.email = email;
        this.phone = phone;
        this.department = department;
        this.eligible = eligible;
        super.setId(id);
        super.setRole(UserRole.STUDENT);
    }

    public int getUserId() {
        return userId;
    }

    public void setUserId(int userId) {
        this.userId = userId;
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        if (ValidationUtil.isBlank(fullName)) {
            throw new IllegalArgumentException("Full name cannot be blank.");
        }
        this.fullName = fullName.trim();
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        if (!ValidationUtil.isValidEmail(email)) {
            throw new IllegalArgumentException("Enter a valid email address.");
        }
        this.email = email.trim();
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        if (!ValidationUtil.isValidPhone(phone)) {
            throw new IllegalArgumentException("Enter a valid phone number.");
        }
        this.phone = phone.trim();
    }

    public String getDepartment() {
        return department;
    }

    public void setDepartment(String department) {
        if (ValidationUtil.isBlank(department)) {
            throw new IllegalArgumentException("Department cannot be blank.");
        }
        this.department = department.trim();
    }

    public boolean isEligible() {
        return eligible;
    }

    public void setEligible(boolean eligible) {
        this.eligible = eligible;
    }

    @Override
    public String getDisplayName() {
        return fullName == null ? "" : fullName;
    }
}
