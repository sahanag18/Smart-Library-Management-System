package ui.panels;

import exception.LibraryException;
import model.Student;
import service.StudentService;
import ui.UITheme;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.List;

public class StudentPanel extends JPanel {
    private final StudentService studentService = new StudentService();
    private final JTextField search = new JTextField();
    private final DefaultTableModel model = new DefaultTableModel(
            new Object[]{"ID", "Name", "Email", "Phone", "Department", "Username", "Eligible"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable table = new JTable(model);

    public StudentPanel() {
        setLayout(new BorderLayout(10, 10));
        setBackground(UITheme.BACKGROUND);
        add(UITheme.titleLabel("Student Management"), BorderLayout.NORTH);
        JPanel card = UITheme.card(14);
        card.setLayout(new BorderLayout(10, 10));
        JPanel toolbar = new JPanel(new BorderLayout());
        toolbar.setOpaque(false);
        search.setPreferredSize(new Dimension(280, 36));
        toolbar.add(search, BorderLayout.WEST);
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        actions.setOpaque(false);
        JButton searchButton = UITheme.primaryButton("Search");
        JButton edit = new JButton("Edit");
        JButton delete = new JButton("Delete");
        actions.add(searchButton);
        actions.add(edit);
        actions.add(delete);
        toolbar.add(actions, BorderLayout.EAST);
        UITheme.styleTable(table);
        card.add(toolbar, BorderLayout.NORTH);
        card.add(new JScrollPane(table), BorderLayout.CENTER);
        add(card, BorderLayout.CENTER);

        searchButton.addActionListener(event -> refresh());
        edit.addActionListener(event -> editSelected());
        delete.addActionListener(event -> deleteSelected());
        refresh();
    }

    public final void refresh() {
        model.setRowCount(0);
        try {
            List<Student> students = studentService.findAll();
            String term = search.getText().trim().toLowerCase();
            for (Student student : students) {
                if (!term.isEmpty()
                        && !student.getFullName().toLowerCase().contains(term)
                        && !student.getEmail().toLowerCase().contains(term)
                        && !student.getDepartment().toLowerCase().contains(term)) {
                    continue;
                }
                model.addRow(new Object[]{
                        student.getId(), student.getFullName(), student.getEmail(),
                        student.getPhone(), student.getDepartment(),
                        student.getUsername(), student.isEligible() ? "Yes" : "No"
                });
            }
        } catch (LibraryException ex) {
            UITheme.showError(this, ex.getMessage());
        }
    }

    private Student selectedStudent() {
        int row = table.getSelectedRow();
        if (row < 0) {
            UITheme.showError(this, "Select a student first.");
            return null;
        }
        int id = Integer.parseInt(model.getValueAt(row, 0).toString());
        try {
            return studentService.findById(id);
        } catch (LibraryException ex) {
            UITheme.showError(this, ex.getMessage());
            return null;
        }
    }

    private void editSelected() {
        Student student = selectedStudent();
        if (student == null) {
            return;
        }
        JPanel form = new JPanel(new GridLayout(0, 2, 8, 8));
        JTextField name = new JTextField(student.getFullName());
        JTextField email = new JTextField(student.getEmail());
        JTextField phone = new JTextField(student.getPhone());
        JTextField department = new JTextField(student.getDepartment());
        JCheckBox eligible = new JCheckBox("Eligible", student.isEligible());
        form.add(new JLabel("Full Name"));
        form.add(name);
        form.add(new JLabel("Email"));
        form.add(email);
        form.add(new JLabel("Phone"));
        form.add(phone);
        form.add(new JLabel("Department"));
        form.add(department);
        form.add(new JLabel());
        form.add(eligible);
        if (JOptionPane.showConfirmDialog(this, form, "Edit Student",
                JOptionPane.OK_CANCEL_OPTION) == JOptionPane.OK_OPTION) {
            student.setFullName(name.getText().trim());
            student.setEmail(email.getText().trim());
            student.setPhone(phone.getText().trim());
            student.setDepartment(department.getText().trim());
            student.setEligible(eligible.isSelected());
            try {
                studentService.update(student);
                UITheme.showSuccess(this, "Student updated successfully.");
                refresh();
            } catch (LibraryException ex) {
                UITheme.showError(this, ex.getMessage());
            }
        }
    }

    private void deleteSelected() {
        Student student = selectedStudent();
        if (student == null) {
            return;
        }
        int result = JOptionPane.showConfirmDialog(this,
                "Delete " + student.getFullName() + "?",
                "Confirm Delete",
                JOptionPane.YES_NO_OPTION);
        if (result == JOptionPane.YES_OPTION) {
            try {
                studentService.delete(student.getId());
                UITheme.showSuccess(this, "Student deleted successfully.");
                refresh();
            } catch (LibraryException ex) {
                UITheme.showError(this, ex.getMessage());
            }
        }
    }
}
