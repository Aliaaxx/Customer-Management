package com.orderking.desktop.ui;

import com.orderking.desktop.api.CustomerApiClient;
import com.orderking.desktop.model.Customer;
import com.orderking.desktop.model.CustomerPage;
import com.orderking.desktop.model.CustomerSearch;

import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingWorker;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.util.List;
import java.util.Optional;

public class MainFrame extends JFrame {

    private static final String[] COLUMNS = {"ID", "Name", "Email", "Phone", "Created At"};

    private final CustomerApiClient apiClient = new CustomerApiClient();
    private final DefaultTableModel tableModel = new DefaultTableModel(COLUMNS, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable table = new JTable(tableModel);
    private final JLabel pageInfoLabel = new JLabel();
    private final JButton prevButton = new JButton("Previous");
    private final JButton nextButton = new JButton("Next");
    private final JTextField searchField = new JTextField(18);
    private final JComboBox<String> searchByCombo = new JComboBox<>(new String[]{
            "All fields", "Name", "Email", "Phone"
    });

    private int currentPage = 0;
    private int totalPages = 0;
    private CustomerSearch activeSearch = CustomerSearch.empty();

    public MainFrame() {
        super("Customer Management");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(900, 520);
        setLocationRelativeTo(null);

        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);

        JButton addButton = new JButton("Add");
        JButton editButton = new JButton("Edit");
        JButton deleteButton = new JButton("Delete");
        JButton refreshButton = new JButton("Refresh");

        addButton.addActionListener(e -> onAdd());
        editButton.addActionListener(e -> onEdit());
        deleteButton.addActionListener(e -> onDelete());
        refreshButton.addActionListener(e -> loadPage(currentPage));
        prevButton.addActionListener(e -> loadPage(currentPage - 1));
        nextButton.addActionListener(e -> loadPage(currentPage + 1));

        JButton searchButton = new JButton("Search");
        JButton clearSearchButton = new JButton("Clear");
        searchButton.addActionListener(e -> applySearch());
        clearSearchButton.addActionListener(e -> clearSearch());
        searchField.addActionListener(e -> applySearch());

        JPanel toolbar = new JPanel(new FlowLayout(FlowLayout.LEFT));
        toolbar.add(addButton);
        toolbar.add(editButton);
        toolbar.add(deleteButton);
        toolbar.add(refreshButton);
        toolbar.add(prevButton);
        toolbar.add(nextButton);
        toolbar.add(pageInfoLabel);

        JPanel searchPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        searchPanel.add(new JLabel("Search:"));
        searchPanel.add(searchField);
        searchPanel.add(searchByCombo);
        searchPanel.add(searchButton);
        searchPanel.add(clearSearchButton);

        JPanel north = new JPanel();
        north.setLayout(new BoxLayout(north, BoxLayout.Y_AXIS));
        north.add(toolbar);
        north.add(searchPanel);

        getContentPane().setLayout(new BorderLayout(8, 8));
        getContentPane().add(north, BorderLayout.NORTH);
        getContentPane().add(new JScrollPane(table), BorderLayout.CENTER);
        getContentPane().add(new JLabel(" API: " + CustomerApiClient.BASE_URL), BorderLayout.SOUTH);
    }

    public void loadCustomers() {
        loadPage(0);
    }

    private void applySearch() {
        activeSearch = CustomerSearch.byField(getSearchFieldKey(), searchField.getText());
        loadPage(0);
    }

    private void clearSearch() {
        searchField.setText("");
        activeSearch = CustomerSearch.empty();
        loadPage(0);
    }

    private String getSearchFieldKey() {
        int index = searchByCombo.getSelectedIndex();
        if (index == 1) {
            return "name";
        }
        if (index == 2) {
            return "email";
        }
        if (index == 3) {
            return "phone";
        }
        return "all";
    }

    private void loadPage(int page) {
        if (page < 0) {
            return;
        }
        setEnabled(false);
        new SwingWorker<CustomerPage, Void>() {
            @Override
            protected CustomerPage doInBackground() throws Exception {
                return apiClient.fetchPage(page, CustomerApiClient.DEFAULT_PAGE_SIZE, activeSearch);
            }

            @Override
            protected void done() {
                setEnabled(true);
                try {
                    CustomerPage result = get();
                    currentPage = result.getPage();
                    totalPages = result.getTotalPages();
                    populateTable(result.getContent());
                    updatePaginationControls(result);
                } catch (Exception ex) {
                    handleError(ex);
                }
            }
        }.execute();
    }

    private void updatePaginationControls(CustomerPage page) {
        long total = page.getTotalElements();
        pageInfoLabel.setText(String.format(
                "Page %d of %d (%d customers)",
                currentPage + 1,
                Math.max(totalPages, 1),
                total));
        prevButton.setEnabled(!page.isFirst());
        nextButton.setEnabled(!page.isLast());
    }

    private void populateTable(List<Customer> customers) {
        tableModel.setRowCount(0);
        for (Customer customer : customers) {
            tableModel.addRow(new Object[]{
                    customer.getId(),
                    customer.getName(),
                    customer.getEmail(),
                    customer.getPhone() != null ? customer.getPhone() : "",
                    formatCreatedAt(customer.getCreatedAt())
            });
        }
    }

    private static String formatCreatedAt(String createdAt) {
        if (createdAt == null || createdAt.isBlank()) {
            return "";
        }
        return createdAt.length() > 19 ? createdAt.substring(0, 19).replace('T', ' ') : createdAt;
    }

    private void onAdd() {
        CustomerDialog dialog = new CustomerDialog(this, "Add Customer", null);
        dialog.setVisible(true);
        dialog.getCustomer().ifPresent(customer -> runMutation(() -> {
            apiClient.create(customer);
            return null;
        }));
    }

    private void onEdit() {
        Optional<Customer> selected = getSelectedCustomer();
        if (selected.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Select a customer to edit.", "Edit", JOptionPane.INFORMATION_MESSAGE);
            return;
        }

        Customer existing = selected.get();
        CustomerDialog dialog = new CustomerDialog(this, "Edit Customer", existing);
        dialog.setVisible(true);
        dialog.getCustomer().ifPresent(updated -> runMutation(() -> {
            apiClient.update(existing.getId(), updated);
            return null;
        }));
    }

    private void onDelete() {
        Optional<Customer> selected = getSelectedCustomer();
        if (selected.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Select a customer to delete.", "Delete", JOptionPane.INFORMATION_MESSAGE);
            return;
        }

        Customer customer = selected.get();
        int choice = JOptionPane.showConfirmDialog(
                this,
                "Delete customer \"" + customer.getName() + "\"?",
                "Confirm Delete",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE);
        if (choice != JOptionPane.YES_OPTION) {
            return;
        }

        runMutation(() -> {
            apiClient.delete(customer.getId());
            return null;
        });
    }

    private Optional<Customer> getSelectedCustomer() {
        int viewRow = table.getSelectedRow();
        if (viewRow < 0) {
            return Optional.empty();
        }
        int modelRow = table.convertRowIndexToModel(viewRow);
        Customer customer = new Customer();
        customer.setId((Long) tableModel.getValueAt(modelRow, 0));
        customer.setName((String) tableModel.getValueAt(modelRow, 1));
        customer.setEmail((String) tableModel.getValueAt(modelRow, 2));
        customer.setPhone((String) tableModel.getValueAt(modelRow, 3));
        return Optional.of(customer);
    }

    private void runMutation(MutationTask task) {
        setEnabled(false);
        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() throws Exception {
                task.run();
                return null;
            }

            @Override
            protected void done() {
                setEnabled(true);
                try {
                    get();
                    loadPage(currentPage);
                } catch (Exception ex) {
                    handleError(ex);
                }
            }
        }.execute();
    }

    private void handleError(Exception ex) {
        if (CustomerApiClient.isUnreachable(ex)) {
            JOptionPane.showMessageDialog(
                    this,
                    "Cannot reach the API at " + CustomerApiClient.BASE_URL + ".\n"
                            + "Make sure the Spring Boot backend is running.",
                    "Connection Error",
                    JOptionPane.ERROR_MESSAGE);
            return;
        }

        String message = ex.getMessage() != null ? ex.getMessage() : "An unexpected error occurred.";
        JOptionPane.showMessageDialog(this, message, "Error", JOptionPane.ERROR_MESSAGE);
    }

    @FunctionalInterface
    private interface MutationTask {
        Object run() throws Exception;
    }
}
