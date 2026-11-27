package queuemate.app;

import queuemate.client.TcpClient;
import queuemate.client.Ui;
import queuemate.common.QueueState;

import javax.swing.*;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.border.MatteBorder;
import java.awt.*;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/** Single-window composition of independent admin and customer TCP sessions. */
public final class UnifiedMain {
    private final TcpClient adminClient = new TcpClient();
    private final List<CustomerView> customers = new ArrayList<>();
    private final CardLayout cards = new CardLayout();
    private final JPanel views = new JPanel(cards);
    private final JLabel connection = Ui.label("● Connecting to server...", 13, Ui.TERRACOTTA);
    private final JButton adminNav = Ui.button("Admin Dashboard");
    private final JButton customerNav = Ui.button("Customer Dashboard");
    private final JTabbedPane customerTabs = new JTabbedPane();
    private static final DateTimeFormatter ACTIVITY_TIME = DateTimeFormatter.ofPattern("HH:mm:ss");
    private JFrame frame;
    private AdminView adminView;
    private int customerNumber = 1;

    public static void main(String[] args) {
        Ui.setup();
        SwingUtilities.invokeLater(() -> new UnifiedMain().show());
    }

    private void show() {
        frame = new JFrame("QueueMate — Virtual Queue Management System");
        frame.setDefaultCloseOperation(WindowConstants.DO_NOTHING_ON_CLOSE);
        frame.setMinimumSize(new Dimension(1050, 680));
        frame.setSize(1180, 760);
        frame.setLocationByPlatform(true);
        frame.getContentPane().setBackground(Ui.IVORY);
        frame.setLayout(new BorderLayout());

        frame.add(buildNavigation(), BorderLayout.NORTH);
        adminView = new AdminView();
        views.add(adminView, "admin");
        views.add(buildCustomerView(), "customer");
        frame.add(views, BorderLayout.CENTER);
        frame.addWindowListener(new WindowAdapter() {
            @Override public void windowClosing(WindowEvent e) { closeAllSessions(); frame.dispose(); }
        });

        frame.setVisible(true);
        connectAdminInBackground();
    }

    private JPanel buildNavigation() {
        JPanel nav = new JPanel(new BorderLayout(18, 0));
        nav.setBackground(Color.WHITE);
        nav.setBorder(new CompoundBorder(new MatteBorder(0, 0, 1, 0, Ui.BEIGE), new EmptyBorder(14, 24, 14, 24)));

        JPanel brand = new JPanel();
        brand.setOpaque(false);
        brand.setLayout(new BoxLayout(brand, BoxLayout.Y_AXIS));
        brand.add(Ui.label("QueueMate", 25, Ui.BURGUNDY));
        brand.add(Ui.label("Virtual Queue Management System", 12, Ui.CHARCOAL));
        nav.add(brand, BorderLayout.WEST);

        JPanel navigation = new JPanel(new FlowLayout(FlowLayout.CENTER, 8, 0));
        navigation.setOpaque(false);
        styleNav(adminNav, true);
        styleNav(customerNav, false);
        adminNav.addActionListener(e -> showView("admin"));
        customerNav.addActionListener(e -> showView("customer"));
        navigation.add(adminNav);
        navigation.add(customerNav);
        nav.add(navigation, BorderLayout.CENTER);

        connection.setHorizontalAlignment(SwingConstants.RIGHT);
        nav.add(connection, BorderLayout.EAST);
        return nav;
    }

    private void showView(String view) {
        cards.show(views, view);
        styleNav(adminNav, "admin".equals(view));
        styleNav(customerNav, "customer".equals(view));
    }

    private void styleNav(JButton button, boolean selected) {
        button.setFont(new Font("Segoe UI", Font.BOLD, 13));
        button.setBorder(new EmptyBorder(9, 14, 9, 14));
        button.setFocusPainted(false);
        button.setOpaque(true);
        button.setBorderPainted(false);
        button.setBackground(selected ? Ui.BURGUNDY : Ui.BEIGE);
        button.setForeground(selected ? Color.WHITE : Ui.CHARCOAL);
    }

    private JPanel buildCustomerView() {
        JPanel wrapper = new JPanel(new BorderLayout(10, 10));
        wrapper.setOpaque(false);
        wrapper.setBorder(new EmptyBorder(18, 24, 24, 24));
        JPanel toolbar = new JPanel(new BorderLayout());
        toolbar.setOpaque(false);
        JLabel title = Ui.label("Customer Dashboard", 22, Ui.CHARCOAL);
        toolbar.add(title, BorderLayout.WEST);
        JButton add = Ui.button("+ Demo Customer");
        add.setToolTipText("Create another independent customer TCP session");
        add.addActionListener(e -> addCustomer());
        toolbar.add(add, BorderLayout.EAST);
        wrapper.add(toolbar, BorderLayout.NORTH);
        customerTabs.setBackground(Ui.IVORY);
        customerTabs.setFont(new Font("Segoe UI", Font.BOLD, 13));
        customerTabs.setTabLayoutPolicy(JTabbedPane.SCROLL_TAB_LAYOUT);
        customerTabs.setBorder(new EmptyBorder(0, 0, 0, 0));
        wrapper.add(customerTabs, BorderLayout.CENTER);
        addCustomer();
        return wrapper;
    }

    private void addCustomer() {
        String defaultName = "Customer " + customerNumber++;
        CustomerView view = new CustomerView(defaultName);
        customers.add(view);
        customerTabs.addTab(defaultName, view);
        customerTabs.setSelectedComponent(view);
        updateConnectionText();
    }

    private void connectAdminInBackground() {
        Thread connector = new Thread(() -> {
            try {
                adminClient.connect("127.0.0.1", 5050, "ADMIN", "Administrator",
                        state -> SwingUtilities.invokeLater(() -> adminView.update(state)),
                        message -> SwingUtilities.invokeLater(() -> adminView.log(message)));
                SwingUtilities.invokeLater(() -> {
                    adminView.setConnected(true);
                    updateConnectionText();
                });
            } catch (Exception e) {
                SwingUtilities.invokeLater(() -> {
                    adminView.setConnected(false);
                    adminView.log("Server unavailable. Start the QueueMate server first.");
                    updateConnectionText();
                });
            }
        }, "QueueMate-admin-connect");
        connector.setDaemon(true);
        connector.start();
    }

    private void updateConnectionText() {
        long connectedCustomers = customers.stream().filter(c -> c.client.isConnected()).count();
        boolean any = adminClient.isConnected() || connectedCustomers > 0;
        connection.setText((any ? "● TCP connected" : "● TCP server unavailable")
                + "  |  " + connectedCustomers + " connected / " + customers.size() + " customer tab(s)");
        connection.setForeground(any ? Ui.BURGUNDY : Ui.TERRACOTTA);
    }

    private void closeAllSessions() {
        adminClient.close();
        customers.forEach(customer -> customer.client.close());
    }

    private final class AdminView extends JPanel {
        private final JLabel serving = Ui.label("—", 28, Ui.CHARCOAL);
        private final JLabel waiting = Ui.label("0", 25, Ui.CHARCOAL);
        private final JLabel completed = Ui.label("0", 25, Ui.CHARCOAL);
        private final JLabel skipped = Ui.label("0", 25, Ui.CHARCOAL);
        private final DefaultListModel<String> queueModel = new DefaultListModel<>();
        private final JList<String> queueList = new JList<>(queueModel);
        private final JTextArea activity = new JTextArea(7, 20);
        private final JButton callNext = Ui.button("Call Next");
        private final JButton complete = Ui.button("Complete Current");
        private final JButton skip = Ui.button("Skip Current");
        private final JButton reset = Ui.button("Reset Queue");
        private final JLabel status = Ui.label("● Connecting...", 12, Ui.TERRACOTTA);

        AdminView() {
            setOpaque(false);
            setBorder(new EmptyBorder(18, 24, 24, 24));
            setLayout(new BorderLayout(16, 16));
            JPanel heading = new JPanel(new BorderLayout());
            heading.setOpaque(false);
            heading.add(Ui.label("Admin Dashboard", 22, Ui.CHARCOAL), BorderLayout.WEST);
            heading.add(status, BorderLayout.EAST);
            add(heading, BorderLayout.NORTH);

            JPanel content = new JPanel(new BorderLayout(16, 16));
            content.setOpaque(false);
            JPanel metrics = new JPanel(new GridLayout(1, 4, 12, 0));
            metrics.setOpaque(false);
            metrics.add(metric("NOW SERVING", serving));
            metrics.add(metric("WAITING", waiting));
            metrics.add(metric("COMPLETED", completed));
            metrics.add(metric("SKIPPED", skipped));
            content.add(metrics, BorderLayout.NORTH);

            JPanel queueCard = Ui.card();
            queueCard.setLayout(new BorderLayout(8, 8));
            queueCard.setPreferredSize(new Dimension(0, 220));
            queueCard.setMaximumSize(new Dimension(Integer.MAX_VALUE, 220));
            queueCard.add(Ui.label("Waiting Queue  ·  Token / Customer / Status", 17, Ui.CHARCOAL), BorderLayout.NORTH);
            queueList.setFont(new Font("Segoe UI", Font.BOLD, 16));
            queueList.setBackground(Color.WHITE);
            queueList.setFixedCellHeight(30);
            queueCard.add(new JScrollPane(queueList), BorderLayout.CENTER);

            JPanel leftColumn = new JPanel();
            leftColumn.setOpaque(false);
            leftColumn.setLayout(new BoxLayout(leftColumn, BoxLayout.Y_AXIS));
            leftColumn.add(queueCard);
            leftColumn.add(Box.createVerticalStrut(12));
            JPanel log = Ui.card();
            log.setLayout(new BorderLayout(6, 6));
            log.add(Ui.label("Recent Activity", 16, Ui.CHARCOAL), BorderLayout.NORTH);
            activity.setEditable(false); activity.setLineWrap(true); activity.setWrapStyleWord(true); activity.setBackground(Color.WHITE);
            log.add(new JScrollPane(activity), BorderLayout.CENTER);
            leftColumn.add(log);
            content.add(leftColumn, BorderLayout.CENTER);

            JPanel right = new JPanel();
            right.setOpaque(false);
            right.setPreferredSize(new Dimension(245, 0));
            right.setLayout(new BoxLayout(right, BoxLayout.Y_AXIS));
            JPanel actions = Ui.card();
            actions.setLayout(new GridLayout(4, 1, 8, 8));
            actions.add(callNext); actions.add(complete); actions.add(skip); actions.add(reset);
            callNext.addActionListener(e -> adminClient.command("CALL_NEXT"));
            complete.addActionListener(e -> adminClient.command("COMPLETE"));
            skip.addActionListener(e -> adminClient.command("SKIP"));
            reset.addActionListener(e -> {
                if (JOptionPane.showConfirmDialog(frame, "Reset the queue and token sequence?", "Confirm reset", JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION) adminClient.command("RESET");
            });
            right.add(actions);
            content.add(right, BorderLayout.EAST);
            add(content, BorderLayout.CENTER);
            setConnected(false);
        }

        private JPanel metric(String title, JLabel value) {
            JPanel card = Ui.card(); card.setLayout(new BorderLayout(5, 5));
            card.add(Ui.label(title, 11, Ui.BURGUNDY), BorderLayout.NORTH); card.add(value, BorderLayout.CENTER); return card;
        }

        void setConnected(boolean connected) {
            status.setText(connected ? "● Connected" : "● Not connected");
            status.setForeground(connected ? Ui.BURGUNDY : Ui.TERRACOTTA);
            updateButtons(null);
        }

        void update(QueueState state) {
            serving.setText(state.serving); waiting.setText(String.valueOf(state.waiting)); completed.setText(String.valueOf(state.completed)); skipped.setText(String.valueOf(state.skipped));
            queueModel.clear();
            if (state.queue.isEmpty()) {
                queueModel.addElement("No customers are waiting");
            } else {
                for (int i = 0; i < state.queue.size(); i++) {
                    String customer = i < state.queueCustomers.size() && !state.queueCustomers.get(i).isBlank() ? state.queueCustomers.get(i) : "—";
                    queueModel.addElement(String.format("%-8s  %-24s  WAITING", state.queue.get(i), customer));
                }
            }
            updateButtons(state);
        }

        private void updateButtons(QueueState state) {
            boolean connected = adminClient.isConnected();
            boolean hasCurrent = state != null ? !"—".equals(state.serving) : false;
            boolean hasWaiting = state != null && state.waiting > 0;
            callNext.setEnabled(connected && !hasCurrent && hasWaiting);
            complete.setEnabled(connected && hasCurrent); skip.setEnabled(connected && hasCurrent); reset.setEnabled(connected);
        }

        void log(String message) { activity.append("[" + LocalTime.now().format(ACTIVITY_TIME) + "] " + message + "\n"); activity.setCaretPosition(activity.getDocument().getLength()); }
    }

    private final class CustomerView extends JPanel {
        private final TcpClient client = new TcpClient();
        private final JTextField name = new JTextField(20);
        private final JButton request = Ui.button("Get My Token");
        private final JLabel token = Ui.label("—", 64, Ui.CHARCOAL);
        private final JLabel now = valueLabel(); private final JLabel position = valueLabel(); private final JLabel ahead = valueLabel(); private final JLabel count = valueLabel();
        private final JLabel status = Ui.label("Enter a name, then request a token.", 14, Ui.BURGUNDY);

        CustomerView(String defaultName) {
            setOpaque(false); setBorder(new EmptyBorder(0, 0, 0, 0)); setLayout(new BorderLayout(14, 14));
            name.setText(defaultName); name.setFont(new Font("Segoe UI", Font.PLAIN, 15));
            JPanel welcome = Ui.card(); welcome.setLayout(new BorderLayout(8, 8));
            welcome.add(Ui.label("Join the line without standing in it", 20, Ui.CHARCOAL), BorderLayout.NORTH);
            JPanel form = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0)); form.setOpaque(false);
            form.add(new JLabel("Customer name")); form.add(name); form.add(request); welcome.add(form, BorderLayout.CENTER); add(welcome, BorderLayout.NORTH);

            JPanel center = new JPanel(new GridLayout(1, 2, 14, 0)); center.setOpaque(false);
            JPanel tokenCard = Ui.card(); tokenCard.setLayout(new BorderLayout(6, 6)); tokenCard.setBorder(new CompoundBorder(new LineBorder(Ui.BURGUNDY, 2), new EmptyBorder(16, 18, 16, 18))); tokenCard.add(Ui.label("ASSIGNED TOKEN", 12, Ui.BURGUNDY), BorderLayout.NORTH); token.setHorizontalAlignment(SwingConstants.CENTER); tokenCard.add(token, BorderLayout.CENTER); center.add(tokenCard);
            JPanel info = Ui.card(); info.setLayout(new GridLayout(4, 1, 8, 8)); info.add(infoRow("Now serving", now)); info.add(infoRow("Your position", position)); info.add(infoRow("People ahead", ahead)); info.add(infoRow("Waiting count", count)); center.add(info); add(center, BorderLayout.CENTER);
            JPanel footer = Ui.card(); footer.setLayout(new BorderLayout()); footer.add(Ui.label("Live status", 13, Ui.CHARCOAL), BorderLayout.NORTH); footer.add(status, BorderLayout.CENTER); add(footer, BorderLayout.SOUTH);
            request.addActionListener(e -> requestToken());
        }

        private JLabel valueLabel() { return Ui.label("—", 20, Ui.CHARCOAL); }
        private JPanel infoRow(String title, JLabel value) { JPanel row = new JPanel(new BorderLayout()); row.setBackground(Color.WHITE); row.add(Ui.label(title, 12, Ui.BURGUNDY), BorderLayout.WEST); row.add(value, BorderLayout.EAST); return row; }

        private void requestToken() {
            String customerName = name.getText().trim();
            if (customerName.isEmpty()) { status.setText("Please enter your name first."); return; }
            request.setEnabled(false); status.setText("Connecting to TCP server...");
            if (client.isConnected()) { client.command("REQUEST_TOKEN"); return; }
            Thread connector = new Thread(() -> {
                try {
                    client.connect("127.0.0.1", 5050, "CUSTOMER", customerName,
                            state -> SwingUtilities.invokeLater(() -> update(state)),
                            message -> SwingUtilities.invokeLater(() -> message(message)));
                    client.command("REQUEST_TOKEN");
                    SwingUtilities.invokeLater(() -> { status.setText("Connected over TCP."); updateConnectionText(); });
                } catch (Exception e) {
                    SwingUtilities.invokeLater(() -> { request.setEnabled(true); status.setText("Could not connect. Start the server and try again."); updateConnectionText(); });
                }
            }, "QueueMate-customer-connect");
            connector.setDaemon(true); connector.start();
        }

        private void update(QueueState state) {
            now.setText(state.serving); position.setText(state.position == 0 ? "—" : String.valueOf(state.position)); ahead.setText(state.position == 0 ? "—" : String.valueOf(state.ahead)); count.setText(String.valueOf(state.waiting));
            token.setText(state.myToken.isBlank() ? "—" : state.myToken);
            if (state.myToken.isBlank()) request.setEnabled(true);
            if (!state.message.isBlank()) status.setText(state.message);
            else if (state.myToken.isBlank()) status.setText("Ready for a new token.");
            else if ("WAITING".equals(state.myStatus)) status.setText("Waiting in the queue.");
            updateConnectionText();
        }

        private void message(String message) {
            status.setText(message);
            if (message.startsWith("Your token is")) token.setText(client.myToken());
            if (message.contains("already have")) request.setEnabled(false);
            updateConnectionText();
        }
    }
}
