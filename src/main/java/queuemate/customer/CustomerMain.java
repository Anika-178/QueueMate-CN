package queuemate.customer;

import queuemate.client.TcpClient;
import queuemate.client.Ui;
import queuemate.common.QueueState;

import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTabbedPane;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.WindowConstants;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.ArrayList;
import java.util.List;

public final class CustomerMain {
    private final List<CustomerTab> customerTabs = new ArrayList<>();
    private final JTabbedPane tabs = new JTabbedPane();
    private final JLabel connection = Ui.label("● 0 connected / 0 customer tabs", 13, Ui.TERRACOTTA);
    private JFrame frame;
    private int nextCustomerNumber = 1;

    public static void main(String[] args) {
        Ui.setup();
        SwingUtilities.invokeLater(() -> new CustomerMain().show());
    }

    private void show() {
        frame = new JFrame("QueueMate | Customer Dashboard");
        frame.setDefaultCloseOperation(WindowConstants.DO_NOTHING_ON_CLOSE);
        frame.setSize(900, 680);
        frame.setMinimumSize(new Dimension(760, 600));
        frame.setLocationByPlatform(true);
        frame.getContentPane().setBackground(Ui.IVORY);
        frame.setLayout(new BorderLayout(16, 16));
        frame.add(buildHeader(), BorderLayout.NORTH);

        tabs.setFont(new Font("Segoe UI", Font.BOLD, 13));
        tabs.setBackground(Ui.IVORY);
        tabs.setBorder(new EmptyBorder(0, 24, 24, 24));
        frame.add(tabs, BorderLayout.CENTER);

        frame.addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent event) {
                closeCustomerSessions();
                frame.dispose();
            }
        });

        addCustomer();
        frame.setVisible(true);
    }

    private JPanel buildHeader() {
        JPanel header = new JPanel(new BorderLayout(18, 0));
        header.setBackground(Color.WHITE);
        header.setBorder(new EmptyBorder(20, 28, 8, 28));

        JPanel brand = new JPanel();
        brand.setOpaque(false);
        brand.setLayout(new javax.swing.BoxLayout(brand, javax.swing.BoxLayout.Y_AXIS));
        brand.add(Ui.label("QueueMate", 26, Ui.BURGUNDY));
        brand.add(Ui.label("CUSTOMER DASHBOARD  ·  MULTI-CLIENT DEMO", 12, Ui.CHARCOAL));
        header.add(brand, BorderLayout.WEST);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 0));
        actions.setOpaque(false);
        connection.setHorizontalAlignment(SwingConstants.RIGHT);
        actions.add(connection);
        JButton addCustomer = Ui.button("+ Add Customer");
        addCustomer.setToolTipText("Create another independent TCP customer session");
        addCustomer.addActionListener(event -> addCustomer());
        actions.add(addCustomer);
        header.add(actions, BorderLayout.EAST);
        return header;
    }

    private void addCustomer() {
        String defaultName = "Customer " + nextCustomerNumber++;
        CustomerTab customer = new CustomerTab(defaultName);
        customerTabs.add(customer);
        tabs.addTab(defaultName, customer);
        tabs.setSelectedComponent(customer);
        updateConnectionIndicator();
    }

    private void updateTabTitle(CustomerTab customer) {
        int index = tabs.indexOfComponent(customer);
        if (index < 0) {
            return;
        }
        String enteredName = customer.name.getText().trim();
        tabs.setTitleAt(index, enteredName.isEmpty() ? customer.defaultName : enteredName);
    }

    private void updateConnectionIndicator() {
        long connected = customerTabs.stream()
                .filter(customer -> customer.client.isConnected())
                .count();
        connection.setText("● " + connected + " connected / "
                + customerTabs.size() + " customer tabs");
        connection.setForeground(connected > 0 ? Ui.BURGUNDY : Ui.TERRACOTTA);
    }

    private void closeCustomerSessions() {
        customerTabs.forEach(customer -> customer.client.close());
    }

    private final class CustomerTab extends JPanel {
        private final String defaultName;
        private final TcpClient client = new TcpClient();
        private final JTextField name = new JTextField(20);
        private final JButton getToken = Ui.button("Get My Token");
        private final JLabel token = Ui.label("—", 64, Ui.CHARCOAL);
        private final JLabel nowServing = valueLabel();
        private final JLabel position = valueLabel();
        private final JLabel peopleAhead = valueLabel();
        private final JLabel waitingCount = valueLabel();
        private final JLabel status = Ui.label(
                "Enter your name, then request a token.", 14, Ui.BURGUNDY);

        CustomerTab(String defaultName) {
            this.defaultName = defaultName;
            setOpaque(false);
            setLayout(new BorderLayout(14, 14));
            setBorder(new EmptyBorder(14, 0, 0, 0));

            name.setText(defaultName);
            name.setFont(new Font("Segoe UI", Font.PLAIN, 15));
            name.getDocument().addDocumentListener(new DocumentListener() {
                @Override public void insertUpdate(DocumentEvent event) { updateTabTitle(CustomerTab.this); }
                @Override public void removeUpdate(DocumentEvent event) { updateTabTitle(CustomerTab.this); }
                @Override public void changedUpdate(DocumentEvent event) { updateTabTitle(CustomerTab.this); }
            });

            JPanel welcome = Ui.card();
            welcome.setLayout(new BorderLayout(8, 8));
            welcome.add(Ui.label("Join the line without standing in it", 20, Ui.CHARCOAL),
                    BorderLayout.NORTH);
            JPanel form = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
            form.setOpaque(false);
            form.add(new JLabel("Customer name"));
            form.add(name);
            form.add(getToken);
            welcome.add(form, BorderLayout.CENTER);
            add(welcome, BorderLayout.NORTH);

            JPanel details = new JPanel(new GridLayout(1, 2, 14, 0));
            details.setOpaque(false);

            JPanel tokenCard = Ui.card();
            tokenCard.setLayout(new BorderLayout(8, 8));
            tokenCard.add(Ui.label("ASSIGNED TOKEN", 12, Ui.BURGUNDY), BorderLayout.NORTH);
            token.setHorizontalAlignment(SwingConstants.CENTER);
            tokenCard.add(token, BorderLayout.CENTER);
            details.add(tokenCard);

            JPanel info = Ui.card();
            info.setLayout(new GridLayout(4, 1, 8, 8));
            info.add(infoRow("Now serving", nowServing));
            info.add(infoRow("Your position", position));
            info.add(infoRow("People ahead", peopleAhead));
            info.add(infoRow("Waiting count", waitingCount));
            details.add(info);
            add(details, BorderLayout.CENTER);

            JPanel liveStatus = Ui.card();
            liveStatus.setLayout(new BorderLayout(6, 6));
            liveStatus.add(Ui.label("Live status", 13, Ui.CHARCOAL), BorderLayout.NORTH);
            liveStatus.add(status, BorderLayout.CENTER);
            add(liveStatus, BorderLayout.SOUTH);

            getToken.addActionListener(event -> requestToken());
        }

        private JLabel valueLabel() {
            return Ui.label("—", 20, Ui.CHARCOAL);
        }

        private JPanel infoRow(String label, JLabel value) {
            JPanel row = new JPanel(new BorderLayout());
            row.setBackground(Color.WHITE);
            row.add(Ui.label(label, 12, Ui.BURGUNDY), BorderLayout.WEST);
            row.add(value, BorderLayout.EAST);
            return row;
        }

        private void requestToken() {
            String customerName = name.getText().trim();
            if (customerName.isEmpty()) {
                status.setText("Please enter your name first.");
                return;
            }

            getToken.setEnabled(false);
            status.setText("Connecting to TCP server...");
            if (client.isConnected()) {
                client.command("REQUEST_TOKEN");
                return;
            }

            Thread connector = new Thread(() -> {
                try {
                    client.connect("127.0.0.1", 5050, "CUSTOMER", customerName,
                            state -> SwingUtilities.invokeLater(() -> update(state)),
                            message -> SwingUtilities.invokeLater(() -> message(message)));
                    client.command("REQUEST_TOKEN");
                    SwingUtilities.invokeLater(() -> {
                        status.setText("Connected over TCP.");
                        updateConnectionIndicator();
                    });
                } catch (Exception exception) {
                    SwingUtilities.invokeLater(() -> {
                        getToken.setEnabled(true);
                        status.setText("Could not connect. Start the server and try again.");
                        updateConnectionIndicator();
                    });
                }
            }, "QueueMate-customer-connect");
            connector.setDaemon(true);
            connector.start();
        }

        private void update(QueueState state) {
            nowServing.setText(state.serving);
            position.setText(state.position == 0 ? "—" : String.valueOf(state.position));
            peopleAhead.setText(state.position == 0 ? "—" : String.valueOf(state.ahead));
            waitingCount.setText(String.valueOf(state.waiting));
            token.setText(state.myToken.isBlank() ? "—" : state.myToken);
            if (state.myToken.isBlank()) {
                getToken.setEnabled(true);
            }
            if (!state.message.isBlank()) {
                status.setText(state.message);
            } else if (state.myToken.isBlank()) {
                status.setText("Ready for a new token.");
            } else if ("WAITING".equals(state.myStatus)) {
                status.setText("Waiting in the queue.");
            }
            updateConnectionIndicator();
        }

        private void message(String message) {
            status.setText(message);
            if (message.startsWith("Your token is")) {
                token.setText(client.myToken());
            }
            if (message.contains("already have")) {
                getToken.setEnabled(false);
            }
            updateConnectionIndicator();
        }
    }
}
