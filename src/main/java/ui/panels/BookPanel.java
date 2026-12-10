package ui.panels;

import dao.BookDAO;
import exception.LibraryException;
import model.Book;
import service.BookService;
import ui.UITheme;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.List;

public class BookPanel extends JPanel {
    private final BookService bookService = new BookService();
    private final BookDAO bookDAO = new BookDAO();
    private final JTextField searchField = new JTextField();
    private final JComboBox<String> categoryFilter = new JComboBox<>();
    private final DefaultTableModel model =
            new DefaultTableModel(new Object[]{
                    "ID", "ISBN", "Title", "Author", "Category",
                    "Year", "Total", "Available"
            }, 0) {
                @Override
                public boolean isCellEditable(int row, int column) {
                    return false;
                }
            };
    private final JTable table = new JTable(model);

    public BookPanel() {
        setLayout(new BorderLayout(10, 10));
        setBackground(UITheme.BACKGROUND);
        add(UITheme.titleLabel("Book Management"), BorderLayout.NORTH);

        JPanel card = UITheme.card(14);
        card.setLayout(new BorderLayout(10, 10));

        JPanel toolbar = new JPanel(new BorderLayout(10, 10));
        toolbar.setOpaque(false);
        searchField.setPreferredSize(new Dimension(260, 36));
        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        left.setOpaque(false);
        left.add(searchField);
        left.add(categoryFilter);
        JButton search = UITheme.primaryButton("Search");
        left.add(search);

        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        right.setOpaque(false);
        JButton add = UITheme.primaryButton("Add Book");
        JButton edit = new JButton("Edit");
        JButton delete = new JButton("Delete");
        right.add(add);
        right.add(edit);
        right.add(delete);
        toolbar.add(left, BorderLayout.WEST);
        toolbar.add(right, BorderLayout.EAST);

        UITheme.styleTable(table);
        card.add(toolbar, BorderLayout.NORTH);
        card.add(new JScrollPane(table), BorderLayout.CENTER);
        add(card, BorderLayout.CENTER);

        search.addActionListener(event -> refresh());
        categoryFilter.addActionListener(event -> refresh());
        add.addActionListener(event -> showBookDialog(null));
        edit.addActionListener(event -> {
            Book book = selectedBook();
            if (book != null) {
                showBookDialog(book);
            }
        });
        delete.addActionListener(event -> deleteSelected());
        loadCategories();
        refresh();
    }

    private void loadCategories() {
        Object selected = categoryFilter.getSelectedItem();
        categoryFilter.removeAllItems();
        categoryFilter.addItem("All");
        try {
            for (String category : bookDAO.findCategories()) {
                categoryFilter.addItem(category);
            }
            if (selected != null) {
                categoryFilter.setSelectedItem(selected);
            }
        } catch (Exception ex) {
            UITheme.showError(this, "Could not load book categories.");
        }
    }

    public final void refresh() {
        model.setRowCount(0);
        try {
            List<Book> books = bookService.search(
                    searchField.getText(),
                    categoryFilter.getSelectedItem().toString());
            for (Book book : books) {
                model.addRow(new Object[]{
                        book.getId(), book.getIsbn(), book.getTitle(), book.getAuthor(),
                        book.getCategory(), book.getPublicationYear(),
                        book.getTotalQuantity(), book.getAvailableQuantity()
                });
            }
        } catch (LibraryException ex) {
            UITheme.showError(this, ex.getMessage());
        }
    }

    private Book selectedBook() {
        int row = table.getSelectedRow();
        if (row < 0) {
            UITheme.showError(this, "Select a book first.");
            return null;
        }
        int id = Integer.parseInt(model.getValueAt(row, 0).toString());
        try {
            return bookService.findById(id);
        } catch (LibraryException ex) {
            UITheme.showError(this, ex.getMessage());
            return null;
        }
    }

    private void deleteSelected() {
        Book book = selectedBook();
        if (book == null) {
            return;
        }
        int result = JOptionPane.showConfirmDialog(
                this,
                "Delete \"" + book.getTitle() + "\"?",
                "Confirm Delete",
                JOptionPane.YES_NO_OPTION);
        if (result == JOptionPane.YES_OPTION) {
            try {
                bookService.deleteBook(book.getId());
                UITheme.showSuccess(this, "Book deleted successfully.");
                refresh();
            } catch (LibraryException ex) {
                UITheme.showError(this, ex.getMessage());
            }
        }
    }

    private void showBookDialog(Book existing) {
        JDialog dialog = new JDialog(SwingUtilities.getWindowAncestor(this),
                existing == null ? "Add Book" : "Edit Book", Dialog.ModalityType.APPLICATION_MODAL);
        dialog.setSize(620, 520);
        dialog.setLocationRelativeTo(this);

        JPanel form = new JPanel(new GridLayout(0, 2, 12, 12));
        form.setBorder(new EmptyBorder(20, 20, 20, 20));
        JTextField isbn = new JTextField(existing == null ? "" : existing.getIsbn());
        JTextField title = new JTextField(existing == null ? "" : existing.getTitle());
        JTextField author = new JTextField(existing == null ? "" : existing.getAuthor());
        JTextField publisher = new JTextField(existing == null ? "" : existing.getPublisher());
        JTextField category = new JTextField(existing == null ? "" : existing.getCategory());
        JTextField year = new JTextField(existing == null ? ""
                : String.valueOf(existing.getPublicationYear()));
        JTextField total = new JTextField(existing == null ? "1"
                : String.valueOf(existing.getTotalQuantity()));
        JTextField available = new JTextField(existing == null ? "1"
                : String.valueOf(existing.getAvailableQuantity()));

        form.add(labeled("ISBN", isbn));
        form.add(labeled("Title", title));
        form.add(labeled("Author", author));
        form.add(labeled("Publisher", publisher));
        form.add(labeled("Category", category));
        form.add(labeled("Publication Year", year));
        form.add(labeled("Total Quantity", total));
        form.add(labeled("Available Quantity", available));

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        JButton cancel = new JButton("Cancel");
        JButton save = UITheme.primaryButton("Save");
        actions.add(cancel);
        actions.add(save);
        dialog.add(form, BorderLayout.CENTER);
        dialog.add(actions, BorderLayout.SOUTH);

        cancel.addActionListener(event -> dialog.dispose());
        save.addActionListener(event -> {
            try {
                Book book = existing == null ? new Book() : existing;
                book.setIsbn(isbn.getText().trim());
                book.setTitle(title.getText().trim());
                book.setAuthor(author.getText().trim());
                book.setPublisher(publisher.getText().trim());
                book.setCategory(category.getText().trim());
                book.setPublicationYear(Integer.parseInt(year.getText().trim()));
                book.setTotalQuantity(Integer.parseInt(total.getText().trim()));
                book.setAvailableQuantity(Integer.parseInt(available.getText().trim()));

                if (existing == null) {
                    bookService.addBook(book);
                } else {
                    bookService.updateBook(book);
                }
                dialog.dispose();
                UITheme.showSuccess(this, "Book saved successfully.");
                loadCategories();
                refresh();
            } catch (NumberFormatException ex) {
                UITheme.showError(dialog, "Year and quantities must be numbers.");
            } catch (LibraryException ex) {
                UITheme.showError(dialog, ex.getMessage());
            }
        });
        dialog.setVisible(true);
    }

    private JPanel labeled(String text, JComponent field) {
        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setOpaque(false);
        JLabel label = new JLabel(text);
        label.setForeground(UITheme.TEXT);
        field.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        panel.add(label);
        panel.add(Box.createVerticalStrut(6));
        panel.add(field);
        return panel;
    }
}
