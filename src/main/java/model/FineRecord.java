package model;

import java.time.LocalDate;

public class FineRecord implements Identifiable {
    private int id;
    private int borrowRecordId;
    private int studentId;
    private String studentName;
    private double amount;
    private String status;
    private LocalDate paymentDate;

    public FineRecord() {
    }

    public FineRecord(int borrowRecordId, int studentId, double amount) {
        this.borrowRecordId = borrowRecordId;
        this.studentId = studentId;
        this.amount = amount;
        this.status = amount > 0 ? "PENDING" : "PAID";
    }

    @Override
    public int getId() {
        return id;
    }

    @Override
    public void setId(int id) {
        this.id = id;
    }

    public int getBorrowRecordId() {
        return borrowRecordId;
    }

    public void setBorrowRecordId(int borrowRecordId) {
        this.borrowRecordId = borrowRecordId;
    }

    public int getStudentId() {
        return studentId;
    }

    public void setStudentId(int studentId) {
        this.studentId = studentId;
    }

    public String getStudentName() {
        return studentName;
    }

    public void setStudentName(String studentName) {
        this.studentName = studentName;
    }

    public double getAmount() {
        return amount;
    }

    public void setAmount(double amount) {
        this.amount = amount;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public LocalDate getPaymentDate() {
        return paymentDate;
    }

    public void setPaymentDate(LocalDate paymentDate) {
        this.paymentDate = paymentDate;
    }
}
