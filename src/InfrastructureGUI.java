import javax.swing.*;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.border.MatteBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.table.AbstractTableModel;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.TableColumnModel;
import javax.swing.table.TableRowSorter;
import java.awt.*;
import java.awt.event.KeyEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import java.util.regex.Pattern;

/**
 * Main window: a header, tabbed workspace (Assets dashboard/table + Issues tracker),
 * and a File menu to save and load the asset list as a CSV file.
 */
public class InfrastructureGUI extends JFrame {

    private static final String[] TYPES = {"Road", "Bridge", "Factory", "Streetlight", "SolarPanel", "WaterPipe", "TrafficSignal"};
    private static final String[] PRIORITIES = {"Low", "Medium", "High"};
    private static final String[] ISSUE_STATUSES = {"Reported", "In Progress", "Resolved"};

    // ---------- data ----------
    private final List<Infrastructure> items = new ArrayList<>();
    private final InfrastructureTableModel tableModel = new InfrastructureTableModel();
    private final JTable table = new JTable(tableModel);
    private final TableRowSorter<InfrastructureTableModel> sorter = new TableRowSorter<>(tableModel);

    private final List<Issue> issues = new ArrayList<>();
    private final IssueTableModel issueTableModel = new IssueTableModel();
    private final JTable issueTable = new JTable(issueTableModel);

    // ---------- asset form ----------
    private final JComboBox<String> typeBox = new JComboBox<>(TYPES);
    private final JTextField nameField = new JTextField();
    private final JTextField locationField = new JTextField();
    private final JSlider conditionSlider = new JSlider(1, 10, 5);
    private final JLabel conditionValue = new JLabel();
    private final JLabel extraLabel = new JLabel();
    private final JTextField extraField = new JTextField();

    // ---------- issue form ----------
    private final JComboBox<String> issueAssetBox = new JComboBox<>();
    private final JTextField issueTitleField = new JTextField();
    private final JTextField issueDescField = new JTextField();
    private final JComboBox<String> issuePriorityBox = new JComboBox<>(PRIORITIES);
    private final JComboBox<String> issueStatusBox = new JComboBox<>(ISSUE_STATUSES);
    private final JLabel issueCountLabel = Theme.hint("0 issues");
    private City3DPanel city3DPanel;
    // ---------- table toolbar ----------
    private final Theme.PlaceholderField searchField = new Theme.PlaceholderField("Search name or location...");
    private final JComboBox<String> filterBox = new JComboBox<>(new String[]{"All types", "Road", "Bridge", "Factory", "Streetlight", "SolarPanel", "WaterPipe", "TrafficSignal"});
    private final JLabel countLabel = Theme.hint(" ");
    private final CardLayout tableCards = new CardLayout();
    private final JPanel tableHolder = new JPanel(tableCards);

    // ---------- dashboard cards ----------
    private final Theme.StatCard totalCard = new Theme.StatCard("Total assets", Theme.PRIMARY);
    private final Theme.StatCard costCard = new Theme.StatCard("Total maintenance cost", Theme.WARNING);
    private final Theme.StatCard scheduledCard = new Theme.StatCard("Scheduled maintenance", Theme.SUCCESS);
    private final Theme.StatCard conditionCard = new Theme.StatCard("Average condition", Theme.PURPLE);

    // ---------- header and status bar ----------
    private final JLabel fileLabel = new JLabel();
    private final JLabel statusLabel = new JLabel();

    private File currentFile;
    private boolean unsavedChanges;

    public InfrastructureGUI() {
        setDefaultCloseOperation(WindowConstants.DO_NOTHING_ON_CLOSE);
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                exit();
            }
        });

        setJMenuBar(buildMenuBar());

        JTabbedPane tabs = new JTabbedPane();
        tabs.setFont(Theme.font(Font.BOLD, 13));
        city3DPanel = new City3DPanel(items, issues, () -> markChanged(), () -> loadSampleCity());
        tabs.addTab("3D City View", city3DPanel);
        tabs.addTab("Assets", buildBody());
        tabs.addTab("Issues", buildIssuesTab());

        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(Theme.BACKGROUND);
        root.add(buildHeader(), BorderLayout.NORTH);
        root.add(tabs, BorderLayout.CENTER);
        root.add(buildStatusBar(), BorderLayout.SOUTH);
        setContentPane(root);

        typeBox.addActionListener(e -> updateExtraLabel());
        conditionSlider.addChangeListener(e -> updateConditionLabel());
        updateExtraLabel();
        updateConditionLabel();
        loadSampleCity();
        refresh();
        showStatus("Ready. Fill in the form and click Add asset. Tip: click a row in the table to edit it.");

        setSize(1280, 760);
        setMinimumSize(new Dimension(1000, 600));
        setLocationRelativeTo(null);
        setExtendedState(JFrame.MAXIMIZED_BOTH);
    }

    // =====================================================================
    // Layout
    // =====================================================================

    private JMenuBar buildMenuBar() {
        JMenu fileMenu = new JMenu("File");
        fileMenu.setMnemonic(KeyEvent.VK_F);
        fileMenu.add(menuItem("New", KeyEvent.VK_N, e -> newList()));
        fileMenu.add(menuItem("Open...", KeyEvent.VK_O, e -> openFile()));
        fileMenu.add(menuItem("Save", KeyEvent.VK_S, e -> save()));
        fileMenu.add(menuItem("Save As...", 0, e -> saveAs()));
        fileMenu.addSeparator();
        fileMenu.add(menuItem("Exit", 0, e -> exit()));

        JMenuBar bar = new JMenuBar();
        bar.add(fileMenu);
        return bar;
    }

    private JMenuItem menuItem(String text, int ctrlKey, java.awt.event.ActionListener action) {
        JMenuItem item = new JMenuItem(text);
        if (ctrlKey != 0) {
            item.setAccelerator(KeyStroke.getKeyStroke(ctrlKey,
                    Toolkit.getDefaultToolkit().getMenuShortcutKeyMaskEx()));
        }
        item.addActionListener(action);
        return item;
    }

    /** Dark bar across the top: app title on the left, file name and Open/Save on the right. */
    private JPanel buildHeader() {
        JLabel title = new JLabel("Infrastructure Manager");
        title.setFont(Theme.font(Font.BOLD, 22));
        title.setForeground(Color.WHITE);

        JLabel subtitle = new JLabel("Roads, bridges, factories and streetlights at a glance");
        subtitle.setFont(Theme.font(Font.PLAIN, 13));
        subtitle.setForeground(Theme.HEADER_MUTED);

        JPanel titles = new JPanel(new GridLayout(2, 1, 0, 2));
        titles.setOpaque(false);
        titles.add(title);
        titles.add(subtitle);

        fileLabel.setFont(Theme.font(Font.PLAIN, 13));
        fileLabel.setForeground(Theme.HEADER_MUTED);

        Theme.StyledButton openButton = new Theme.StyledButton("Open", Theme.StyledButton.Kind.GHOST);
        openButton.addActionListener(e -> openFile());
        Theme.StyledButton saveButton = new Theme.StyledButton("Save", Theme.StyledButton.Kind.PRIMARY);
        saveButton.addActionListener(e -> save());

        Box actions = Box.createHorizontalBox();
        actions.add(fileLabel);
        actions.add(Box.createHorizontalStrut(16));
        actions.add(openButton);
        actions.add(Box.createHorizontalStrut(10));
        actions.add(saveButton);

        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(Theme.HEADER);
        header.setBorder(new EmptyBorder(10, 24, 10, 24));
        header.add(titles, BorderLayout.WEST);
        header.add(actions, BorderLayout.EAST);
        return header;
    }

    /** Assets tab: four stat cards, then the form beside the table. */
    private JPanel buildBody() {
        JPanel stats = new JPanel(new GridLayout(1, 4, 16, 0));
        stats.setOpaque(false);
        stats.add(totalCard);
        stats.add(costCard);
        stats.add(scheduledCard);
        stats.add(conditionCard);

        JScrollPane formScroll = new JScrollPane(buildFormCard(),
                ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED, ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        formScroll.setBorder(null);
        formScroll.setOpaque(false);
        formScroll.getViewport().setOpaque(false);
        formScroll.getVerticalScrollBar().setUnitIncrement(16);

        JPanel main = new JPanel(new BorderLayout(16, 0));
        main.setOpaque(false);
        main.add(formScroll, BorderLayout.WEST);
        main.add(buildTableCard(), BorderLayout.CENTER);

        JPanel body = new JPanel(new BorderLayout(0, 14));
        body.setOpaque(false);
        body.setBorder(new EmptyBorder(14, 24, 12, 24));
        body.add(stats, BorderLayout.NORTH);
        body.add(main, BorderLayout.CENTER);
        return body;
    }

    /** Issues tab: report an issue linked to an asset and track its status. */
    private JPanel buildIssuesTab() {
        Theme.RoundedPanel formCard = new Theme.RoundedPanel(new GridBagLayout());
        formCard.setBorder(new EmptyBorder(16, 18, 16, 18));
        formCard.setPreferredSize(new Dimension(330, 365));

        GridBagConstraints c = new GridBagConstraints();
        c.fill = GridBagConstraints.HORIZONTAL;
        c.gridx = 0;
        c.gridwidth = 2;
        c.weightx = 1;
        c.gridy = 0;
        c.insets = new Insets(0, 0, 12, 0);
        formCard.add(Theme.heading("Report issue"), c);
        c.gridwidth = 1;

        addField(formCard, c, 1, Theme.fieldLabel("Asset"), Theme.styleInput(issueAssetBox));
        addField(formCard, c, 2, Theme.fieldLabel("Title"), Theme.styleInput(issueTitleField));
        addField(formCard, c, 3, Theme.fieldLabel("Details"), Theme.styleInput(issueDescField));
        addField(formCard, c, 4, Theme.fieldLabel("Priority"), Theme.styleInput(issuePriorityBox));
        addField(formCard, c, 5, Theme.fieldLabel("Status"), Theme.styleInput(issueStatusBox));

        Theme.StyledButton reportButton = new Theme.StyledButton("Report issue", Theme.StyledButton.Kind.PRIMARY);
        Theme.StyledButton updateStatusButton = new Theme.StyledButton("Update status", Theme.StyledButton.Kind.SECONDARY);
        Theme.StyledButton deleteIssueButton = new Theme.StyledButton("Delete", Theme.StyledButton.Kind.DANGER);

        reportButton.addActionListener(e -> addIssue());
        updateStatusButton.addActionListener(e -> updateSelectedIssueStatus());
        deleteIssueButton.addActionListener(e -> deleteSelectedIssue());

        JPanel editRow = new JPanel(new GridLayout(1, 2, 10, 0));
        editRow.setOpaque(false);
        editRow.add(updateStatusButton);
        editRow.add(deleteIssueButton);

        Theme.StyledButton saveIssuesBtn = new Theme.StyledButton("Save Issues...", Theme.StyledButton.Kind.SECONDARY);
        Theme.StyledButton loadIssuesBtn = new Theme.StyledButton("Load Issues...", Theme.StyledButton.Kind.SECONDARY);
        saveIssuesBtn.addActionListener(e -> saveIssuesToFile());
        loadIssuesBtn.addActionListener(e -> loadIssuesFromFile());
        JPanel fileRow = new JPanel(new GridLayout(1, 2, 10, 0));
        fileRow.setOpaque(false);
        fileRow.add(saveIssuesBtn);
        fileRow.add(loadIssuesBtn);

        c.gridx = 0;
        c.gridwidth = 2;
        c.gridy = 6;
        c.insets = new Insets(4, 0, 8, 0);
        formCard.add(reportButton, c);
        c.gridy = 7;
        c.insets = new Insets(0, 0, 8, 0);
        formCard.add(editRow, c);
        c.gridy = 8;
        c.insets = new Insets(0, 0, 0, 0);
        formCard.add(fileRow, c);
        c.gridy = 9;
        c.weighty = 1;
        formCard.add(Box.createVerticalGlue(), c);

        // Issue table card
        JPanel titleBox = new JPanel(new GridLayout(2, 1, 0, 2));
        titleBox.setOpaque(false);
        titleBox.add(Theme.heading("Reported issues"));
        titleBox.add(issueCountLabel);

        configureIssueTable();
        JScrollPane scroll = new JScrollPane(issueTable);
        scroll.setBorder(new LineBorder(Theme.BORDER));
        scroll.getViewport().setBackground(Theme.SURFACE);

        Theme.RoundedPanel tableCard = new Theme.RoundedPanel(new BorderLayout(0, 14));
        tableCard.add(titleBox, BorderLayout.NORTH);
        tableCard.add(scroll, BorderLayout.CENTER);

        JPanel panel = new JPanel(new BorderLayout(16, 0));
        panel.setOpaque(false);
        panel.setBorder(new EmptyBorder(14, 24, 12, 24));
        panel.add(formCard, BorderLayout.WEST);
        panel.add(tableCard, BorderLayout.CENTER);
        return panel;
    }

    /** The card on the left with the input fields and action buttons. */
    private JPanel buildFormCard() {
        Theme.RoundedPanel card = new Theme.RoundedPanel(new GridBagLayout());
        card.setBorder(new EmptyBorder(16, 18, 16, 18));
        card.setPreferredSize(new Dimension(330, 365));

        Theme.StyledButton clearButton = new Theme.StyledButton("Clear", Theme.StyledButton.Kind.SECONDARY);
        clearButton.setBorder(new EmptyBorder(5, 12, 5, 12));
        clearButton.setToolTipText("Empty the form and deselect the table row");
        clearButton.addActionListener(e -> clearForm());
        JPanel headingRow = new JPanel(new BorderLayout());
        headingRow.setOpaque(false);
        headingRow.add(Theme.heading("Asset details"), BorderLayout.WEST);
        headingRow.add(clearButton, BorderLayout.EAST);

        GridBagConstraints c = new GridBagConstraints();
        c.fill = GridBagConstraints.HORIZONTAL;

        c.gridx = 0;
        c.gridwidth = 2;
        c.weightx = 1;
        c.gridy = 0;
        c.insets = new Insets(0, 0, 12, 0);
        card.add(headingRow, c);
        c.gridwidth = 1;

        addField(card, c, 1, Theme.fieldLabel("Type"), Theme.styleInput(typeBox));
        addField(card, c, 2, Theme.fieldLabel("Name"), Theme.styleInput(nameField));
        addField(card, c, 3, Theme.fieldLabel("Location"), Theme.styleInput(locationField));

        conditionSlider.setOpaque(false);
        conditionSlider.setSnapToTicks(true);
        conditionSlider.setMajorTickSpacing(1);
        conditionValue.setFont(Theme.font(Font.BOLD, 12));
        conditionValue.setPreferredSize(new Dimension(88, 20));
        conditionValue.setHorizontalAlignment(SwingConstants.RIGHT);
        JPanel conditionRow = new JPanel(new BorderLayout(6, 0));
        conditionRow.setOpaque(false);
        conditionRow.add(conditionSlider, BorderLayout.CENTER);
        conditionRow.add(conditionValue, BorderLayout.EAST);
        addField(card, c, 4, Theme.fieldLabel("Condition"), conditionRow);

        extraLabel.setFont(Theme.font(Font.BOLD, 12));
        extraLabel.setForeground(Theme.TEXT);
        addField(card, c, 5, extraLabel, Theme.styleInput(extraField));

        Theme.StyledButton addButton = new Theme.StyledButton("Add asset", Theme.StyledButton.Kind.PRIMARY);
        Theme.StyledButton updateButton = new Theme.StyledButton("Update", Theme.StyledButton.Kind.SECONDARY);
        Theme.StyledButton deleteButton = new Theme.StyledButton("Delete", Theme.StyledButton.Kind.DANGER);
        Theme.StyledButton maintenanceButton =
                new Theme.StyledButton("Schedule maintenance", Theme.StyledButton.Kind.SECONDARY);

        addButton.addActionListener(e -> addItem());
        updateButton.addActionListener(e -> updateSelected());
        deleteButton.addActionListener(e -> deleteSelected());
        maintenanceButton.addActionListener(e -> scheduleSelected());

        JPanel editButtons = new JPanel(new GridLayout(1, 2, 10, 0));
        editButtons.setOpaque(false);
        editButtons.add(updateButton);
        editButtons.add(deleteButton);

        c.gridx = 0;
        c.gridwidth = 2;
        c.gridy = 6;
        c.insets = new Insets(4, 0, 8, 0);
        card.add(addButton, c);
        c.gridy = 7;
        c.insets = new Insets(0, 0, 8, 0);
        card.add(editButtons, c);
        c.gridy = 8;
        c.insets = new Insets(0, 0, 0, 0);
        card.add(maintenanceButton, c);

        c.gridy = 9;
        c.weighty = 1;
        card.add(Box.createVerticalGlue(), c);
        return card;
    }

    /** Puts a label in column 0 and its input in column 1 of the given row. */
    private void addField(JPanel panel, GridBagConstraints c, int row, JComponent label, JComponent input) {
        c.gridy = row;
        c.insets = new Insets(0, 0, 8, 12);
        c.gridx = 0;
        c.weightx = 0;
        label.setPreferredSize(new Dimension(72, label.getPreferredSize().height));
        panel.add(label, c);
        c.insets = new Insets(0, 0, 8, 0);
        c.gridx = 1;
        c.weightx = 1;
        input.setPreferredSize(new Dimension(150, input.getPreferredSize().height));
        panel.add(input, c);
    }

    /** The card on the right: title, search box and type filter, then the table. */
    private JPanel buildTableCard() {
        JPanel titleBox = new JPanel(new GridLayout(2, 1, 0, 2));
        titleBox.setOpaque(false);
        titleBox.add(Theme.heading("Assets"));
        titleBox.add(countLabel);

        Theme.styleInput(searchField);
        searchField.setPreferredSize(new Dimension(260, 36));
        searchField.setMaximumSize(new Dimension(260, 36));
        Theme.styleInput(filterBox);
        filterBox.setPreferredSize(new Dimension(140, 36));
        filterBox.setMaximumSize(new Dimension(140, 36));

        Box filters = Box.createHorizontalBox();
        filters.add(searchField);
        filters.add(Box.createHorizontalStrut(10));
        filters.add(filterBox);

        JPanel toolbar = new JPanel(new BorderLayout());
        toolbar.setOpaque(false);
        toolbar.add(titleBox, BorderLayout.WEST);
        toolbar.add(filters, BorderLayout.EAST);

        configureTable();
        JScrollPane scroll = new JScrollPane(table);
        scroll.setBorder(new LineBorder(Theme.BORDER));
        scroll.getViewport().setBackground(Theme.SURFACE);

        JLabel empty = new JLabel("<html><div style='text-align:center'>"
                + "<span style='font-size:14px'><b>No assets yet</b></span><br><br>"
                + "Fill in the form on the left and click <b>Add asset</b>,<br>or open a saved file with File &gt; Open."
                + "</div></html>", SwingConstants.CENTER);
        empty.setFont(Theme.font(Font.PLAIN, 13));
        empty.setForeground(Theme.MUTED);

        tableHolder.setOpaque(false);
        tableHolder.add(scroll, "table");
        tableHolder.add(empty, "empty");

        searchField.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                applyFilter();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                applyFilter();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                applyFilter();
            }
        });
        filterBox.addActionListener(e -> applyFilter());

        Theme.RoundedPanel card = new Theme.RoundedPanel(new BorderLayout(0, 14));
        card.add(toolbar, BorderLayout.NORTH);
        card.add(tableHolder, BorderLayout.CENTER);
        return card;
    }

    private void configureTable() {
        table.setRowSorter(sorter);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setFillsViewportHeight(true);
        table.setRowHeight(48);
        table.setShowVerticalLines(false);
        table.setShowHorizontalLines(true);
        table.setGridColor(Theme.BORDER);
        table.setIntercellSpacing(new Dimension(0, 1));
        table.setBackground(Theme.SURFACE);
        table.setFont(Theme.font(Font.PLAIN, 14));
        table.getTableHeader().setDefaultRenderer(new HeaderRenderer(6));
        table.getTableHeader().setReorderingAllowed(false);

        TableColumnModel columns = table.getColumnModel();
        columns.getColumn(0).setCellRenderer(new TextRenderer(SwingConstants.LEFT, true));
        columns.getColumn(1).setCellRenderer(new PillRenderer(
                value -> value.toString(),
                value -> Theme.typeColor(value.toString())));
        columns.getColumn(2).setCellRenderer(new NameRenderer(3));
        columns.getColumn(4).setCellRenderer(new ConditionRenderer());
        columns.getColumn(5).setCellRenderer(new TextRenderer(SwingConstants.LEFT, false));
        columns.getColumn(6).setCellRenderer(new TextRenderer(SwingConstants.RIGHT, true));
        columns.getColumn(7).setCellRenderer(new PillRenderer(
                value -> (Boolean) value ? "Scheduled" : "Not scheduled",
                value -> (Boolean) value ? Theme.SUCCESS : Theme.MUTED));

        int[] widths = {55, 100, 190, 0, 165, 140, 110, 130};
        for (int i = 0; i < widths.length; i++) {
            columns.getColumn(i).setPreferredWidth(widths[i]);
        }
        // Location is drawn under the asset name; hide its column while keeping it searchable.
        table.removeColumn(columns.getColumn(3));

        table.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                fillFormFromSelection();
            }
        });
    }

    private void configureIssueTable() {
        issueTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        issueTable.setFillsViewportHeight(true);
        issueTable.setRowHeight(44);
        issueTable.setShowVerticalLines(false);
        issueTable.setShowHorizontalLines(true);
        issueTable.setGridColor(Theme.BORDER);
        issueTable.setIntercellSpacing(new Dimension(0, 1));
        issueTable.setBackground(Theme.SURFACE);
        issueTable.setFont(Theme.font(Font.PLAIN, 14));
        issueTable.getTableHeader().setDefaultRenderer(new HeaderRenderer(-1));
        issueTable.getTableHeader().setReorderingAllowed(false);

        TableColumnModel cols = issueTable.getColumnModel();
        cols.getColumn(0).setCellRenderer(new TextRenderer(SwingConstants.LEFT, true));
        cols.getColumn(1).setCellRenderer(new TextRenderer(SwingConstants.LEFT, false));
        cols.getColumn(2).setCellRenderer(new TextRenderer(SwingConstants.LEFT, true));
        cols.getColumn(3).setCellRenderer(new TextRenderer(SwingConstants.LEFT, false));
        cols.getColumn(4).setCellRenderer(new PillRenderer(
                value -> value.toString(),
                value -> Theme.priorityColor(value.toString())));
        cols.getColumn(5).setCellRenderer(new PillRenderer(
                value -> value.toString(),
                value -> Theme.issueStatusColor(value.toString())));

        int[] widths = {55, 140, 160, 240, 100, 120};
        for (int i = 0; i < widths.length; i++) {
            cols.getColumn(i).setPreferredWidth(widths[i]);
        }
    }

    private JPanel buildStatusBar() {
        statusLabel.setFont(Theme.font(Font.PLAIN, 12));
        statusLabel.setForeground(Theme.MUTED);

        JLabel shortcuts = Theme.hint("Ctrl+N  New     Ctrl+O  Open     Ctrl+S  Save");

        JPanel bar = new JPanel(new BorderLayout());
        bar.setBackground(Theme.SURFACE);
        bar.setBorder(new CompoundBorder(new MatteBorder(1, 0, 0, 0, Theme.BORDER), new EmptyBorder(8, 24, 8, 24)));
        bar.add(statusLabel, BorderLayout.WEST);
        bar.add(shortcuts, BorderLayout.EAST);
        return bar;
    }

    // =====================================================================
    // Asset actions
    // =====================================================================

    private void addItem() {
        Infrastructure item = readForm();
        if (item == null) {
            return;
        }
        items.add(item);
        markChanged();
        clearForm();
        showStatus("Added " + item.getType() + " \"" + item.getname() + "\" (ID #" + item.getId() + ").");
    }

    private void updateSelected() {
        int index = selectedIndex();
        if (index < 0) {
            showError("Select a row in the table to update.");
            return;
        }
        Infrastructure updated = readForm();
        if (updated == null) {
            return;
        }
        if (items.get(index).isMaintenanceScheduled()) {
            updated.scheduleMaintenance();
        }
        items.set(index, updated);
        markChanged();
        showStatus("Updated \"" + updated.getname() + "\".");
    }

    private void deleteSelected() {
        int index = selectedIndex();
        if (index < 0) {
            showError("Select a row in the table to delete.");
            return;
        }
        Infrastructure item = items.get(index);
        int answer = JOptionPane.showConfirmDialog(this,
                "Delete " + item.getType() + " \"" + item.getname() + "\"?",
                "Confirm delete", JOptionPane.YES_NO_OPTION);
        if (answer == JOptionPane.YES_OPTION) {
            items.remove(index);
            markChanged();
            clearForm();
            showStatus("Deleted \"" + item.getname() + "\".");
        }
    }

    private void scheduleSelected() {
        int index = selectedIndex();
        if (index < 0) {
            showError("Select a row in the table to schedule maintenance for.");
            return;
        }
        Infrastructure item = items.get(index);
        item.scheduleMaintenance();
        markChanged();
        showStatus("Maintenance scheduled for \"" + item.getname() + "\".");
    }

    private Infrastructure readForm() {
        try {
            String type = (String) typeBox.getSelectedItem();
            return FileHandler.createInfrastructure(type,
                    nameField.getText(),
                    locationField.getText(),
                    conditionSlider.getValue(),
                    extraField.getText().trim());
        } catch (NumberFormatException e) {
            String field = extraLabel.getText();
            showError(extraField.getText().isBlank() ? field + " is required." : field + " must be a number.");
        } catch (InvalidInputException e) {
            showError(e.getMessage());
        }
        return null;
    }

    private void fillFormFromSelection() {
        int index = selectedIndex();
        if (index < 0) {
            return;
        }
        Infrastructure item = items.get(index);
        typeBox.setSelectedItem(item.getType());
        nameField.setText(item.getname());
        locationField.setText(item.getlocation());
        conditionSlider.setValue(item.getCondition());
        extraField.setText(item.getExtraData());
    }

    private void clearForm() {
        table.clearSelection();
        nameField.setText("");
        locationField.setText("");
        conditionSlider.setValue(5);
        extraField.setText("");
        nameField.requestFocusInWindow();
    }

    private void updateExtraLabel() {
        switch ((String) typeBox.getSelectedItem()) {
            case "Road":
                extraLabel.setText("Length (km)");
                break;
            case "Bridge":
                extraLabel.setText("Span (m)");
                break;
            case "Streetlight":
                extraLabel.setText("Wattage (W)");
                break;
            case "SolarPanel":
                extraLabel.setText("Capacity (kW)");
                break;
            case "WaterPipe":
                extraLabel.setText("Diameter (mm)");
                break;
            case "TrafficSignal":
                extraLabel.setText("Intersections");
                break;
            default:
                extraLabel.setText("Machines");
        }
    }

    private void updateConditionLabel() {
        int value = conditionSlider.getValue();
        conditionValue.setText(value + "   " + Theme.conditionLabel(value));
        conditionValue.setForeground(Theme.conditionColor(value));
    }

    private void applyFilter() {
        List<RowFilter<InfrastructureTableModel, Integer>> filters = new ArrayList<>();
        String text = searchField.getText().trim();
        if (!text.isEmpty()) {
            filters.add(RowFilter.regexFilter("(?i)" + Pattern.quote(text), 2, 3));
        }
        if (filterBox.getSelectedIndex() > 0) {
            filters.add(RowFilter.regexFilter("^" + Pattern.quote((String) filterBox.getSelectedItem()) + "$", 1));
        }
        sorter.setRowFilter(filters.isEmpty() ? null : RowFilter.andFilter(filters));
        updateCountLabel();
    }

    // =====================================================================
    // Issue actions
    // =====================================================================

    private void addIssue() {
        if (items.isEmpty()) {
            showError("Add at least one asset first before reporting an issue.");
            return;
        }
        String assetName = (String) issueAssetBox.getSelectedItem();
        try {
            Issue issue = new Issue(
                    assetName,
                    issueTitleField.getText(),
                    issueDescField.getText(),
                    (String) issuePriorityBox.getSelectedItem(),
                    (String) issueStatusBox.getSelectedItem());
            issues.add(issue);
            issueTableModel.fireTableDataChanged();
            issueCountLabel.setText(issues.size() + " issues");
            issueTitleField.setText("");
            issueDescField.setText("");
            showStatus("Reported issue #" + issue.getIssueId() + " for \"" + assetName + "\".");
        } catch (InvalidInputException e) {
            showError(e.getMessage());
        }
    }

    private void updateSelectedIssueStatus() {
        int row = issueTable.getSelectedRow();
        if (row < 0) {
            showError("Select an issue in the table to update its status.");
            return;
        }
        Issue issue = issues.get(row);
        String newStatus = (String) issueStatusBox.getSelectedItem();
        issue.setStatus(newStatus);
        issueTableModel.fireTableDataChanged();
        showStatus("Updated issue #" + issue.getIssueId() + " status to " + newStatus + ".");
    }

    private void deleteSelectedIssue() {
        int row = issueTable.getSelectedRow();
        if (row < 0) {
            showError("Select an issue in the table to delete.");
            return;
        }
        Issue removed = issues.remove(row);
        issueTableModel.fireTableDataChanged();
        issueCountLabel.setText(issues.size() + " issues");
        showStatus("Deleted issue #" + removed.getIssueId() + ".");
    }

    private void saveIssuesToFile() {
        JFileChooser chooser = createFileChooser();
        if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        File file = chooser.getSelectedFile();
        if (!file.getName().toLowerCase().endsWith(".csv")) {
            file = new File(file.getParentFile(), file.getName() + ".csv");
        }
        try {
            FileHandler.saveIssues(issues, file);
            showStatus("Saved " + issues.size() + " issues to " + file.getName() + ".");
        } catch (IOException e) {
            showError("Could not save issues:\n" + e.getMessage());
        }
    }

    private void loadIssuesFromFile() {
        JFileChooser chooser = createFileChooser();
        if (chooser.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        File file = chooser.getSelectedFile();
        try {
            List<Issue> loaded = FileHandler.loadIssues(file);
            issues.clear();
            issues.addAll(loaded);
            issueTableModel.fireTableDataChanged();
            issueCountLabel.setText(issues.size() + " issues");
            showStatus("Loaded " + loaded.size() + " issues from " + file.getName() + ".");
        } catch (IOException | InvalidInputException e) {
            showError("Could not load issues:\n" + e.getMessage());
        }
    }

    // =====================================================================
    // File handling
    // =====================================================================

    private void loadSampleCity() {
        File sample = new File("sample_assets.csv");
        if (sample.exists()) {
            try {
                items.clear();
                items.addAll(FileHandler.load(sample));
                currentFile = sample;
                unsavedChanges = false;
                refresh();
                showStatus("Loaded sample city (" + items.size() + " assets).");
                return;
            } catch (Exception ignored) {
            }
        }
        items.clear();
        items.add(new Road("Ring Road", "Maadi", 7, 12.5));
        items.add(new Bridge("Nile Bridge", "Downtown", 8, 250.0));
        items.add(new Factory("Clean Steel Plant", "Industrial Zone", 6, 10));
        items.add(new Streetlight("Corniche Lamp #14", "Corniche", 3, 150));
        items.add(new Streetlight("Park Lamp #08", "Park Area", 8, 120));
        items.add(new SolarPanel("District Solar Array", "New Cairo", 9, 45.0));
        items.add(new WaterPipe("Main Trunk Line", "Nasr City", 4, 600.0));
        items.add(new TrafficSignal("Tahrir Junction", "Downtown", 7, 4));
        markChanged();
        showStatus("Loaded 8 sample Smart City assets.");
    }

    private void newList() {
        if (!confirmDiscardChanges()) {
            return;
        }
        items.clear();
        currentFile = null;
        unsavedChanges = false;
        clearForm();
        refresh();
        showStatus("Started a new, empty list.");
    }

    private void openFile() {
        if (!confirmDiscardChanges()) {
            return;
        }
        JFileChooser chooser = createFileChooser();
        if (chooser.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        File file = chooser.getSelectedFile();
        try {
            List<Infrastructure> loaded = FileHandler.load(file);
            items.clear();
            items.addAll(loaded);
            currentFile = file;
            unsavedChanges = false;
            clearForm();
            refresh();
            showStatus("Opened " + file.getName() + " (" + loaded.size() + " assets).");
        } catch (IOException e) {
            showError("Could not read the file:\n" + e.getMessage());
        } catch (InvalidInputException e) {
            showError("The file has invalid data.\n" + e.getMessage());
        }
    }

    private boolean save() {
        if (currentFile == null) {
            return saveAs();
        }
        return writeTo(currentFile);
    }

    private boolean saveAs() {
        JFileChooser chooser = createFileChooser();
        if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
            return false;
        }
        File file = chooser.getSelectedFile();
        if (!file.getName().toLowerCase().endsWith(".csv")) {
            file = new File(file.getParentFile(), file.getName() + ".csv");
        }
        if (file.exists()) {
            int answer = JOptionPane.showConfirmDialog(this,
                    file.getName() + " already exists. Replace it?",
                    "Confirm save", JOptionPane.YES_NO_OPTION);
            if (answer != JOptionPane.YES_OPTION) {
                return false;
            }
        }
        return writeTo(file);
    }

    private boolean writeTo(File file) {
        try {
            FileHandler.save(items, file);
            currentFile = file;
            unsavedChanges = false;
            refresh();
            showStatus("Saved " + items.size() + " assets to " + file.getName() + ".");
            return true;
        } catch (IOException e) {
            showError("Could not save the file:\n" + e.getMessage());
            return false;
        }
    }

    private JFileChooser createFileChooser() {
        JFileChooser chooser = new JFileChooser(currentFile != null ? currentFile.getParentFile() : null);
        chooser.setFileFilter(new FileNameExtensionFilter("CSV files (*.csv)", "csv"));
        return chooser;
    }

    private boolean confirmDiscardChanges() {
        if (!unsavedChanges) {
            return true;
        }
        int answer = JOptionPane.showConfirmDialog(this,
                "You have unsaved changes. Save them first?",
                "Unsaved changes", JOptionPane.YES_NO_CANCEL_OPTION);
        if (answer == JOptionPane.YES_OPTION) {
            return save();
        }
        return answer == JOptionPane.NO_OPTION;
    }

    private void exit() {
        if (confirmDiscardChanges()) {
            dispose();
            System.exit(0);
        }
    }

    // =====================================================================
    // Helpers
    // =====================================================================

    private int selectedIndex() {
        int viewRow = table.getSelectedRow();
        return viewRow < 0 ? -1 : table.convertRowIndexToModel(viewRow);
    }

    private void markChanged() {
        unsavedChanges = true;
        int selected = selectedIndex();
        refresh();
        if (selected >= 0 && selected < items.size()) {
            int viewRow = table.convertRowIndexToView(selected);
            if (viewRow >= 0) {
                table.setRowSelectionInterval(viewRow, viewRow);
            }
        }
    }

    private void refresh() {
        tableModel.fireTableDataChanged();

        int count = items.size();
        double totalCost = 0;
        int scheduled = 0;
        int conditionSum = 0;
        int roads = 0;
        int bridges = 0;
        int factories = 0;
        int streetlights = 0;
        int otherSmart = 0;

        issueAssetBox.removeAllItems();
        for (Infrastructure item : items) {
            issueAssetBox.addItem(item.getname());
            totalCost += item.calculateMaintenanceCost();
            conditionSum += item.getCondition();
            if (item.isMaintenanceScheduled()) {
                scheduled++;
            }
            if (item instanceof Road) {
                roads++;
            } else if (item instanceof Bridge) {
                bridges++;
            } else if (item instanceof Factory) {
                factories++;
            } else if (item instanceof Streetlight) {
                streetlights++;
            } else {
                otherSmart++;
            }
        }

        totalCard.setValue(String.valueOf(count),
                roads + " roads, " + bridges + " bridges, " + factories + " factories, " + streetlights + " streetlights, " + otherSmart + " smart");
        costCard.setValue(String.format("%,.0f", totalCost), "Estimated for all assets");
        scheduledCard.setValue(scheduled + " / " + count,
                count == 0 ? "Nothing to schedule yet" : (count - scheduled) + " not scheduled yet");
        if (count == 0) {
            conditionCard.setValue("-", "Add an asset to see it");
        } else {
            double average = (double) conditionSum / count;
            conditionCard.setValue(String.format("%.1f / 10", average),
                    Theme.conditionLabel((int) Math.round(average)) + " overall");
        }

        tableCards.show(tableHolder, count == 0 ? "empty" : "table");
        updateCountLabel();

        String fileName = currentFile == null ? "Untitled" : currentFile.getName();
        fileLabel.setText(fileName + (unsavedChanges ? "  (unsaved changes)" : ""));
        setTitle((unsavedChanges ? "*" : "") + fileName + " - Infrastructure Manager");
        if (city3DPanel != null) {
            city3DPanel.refreshView();
        }
    }

    private void updateCountLabel() {
        int shown = table.getRowCount();
        int total = items.size();
        countLabel.setText(shown == total ? total + " assets" : "Showing " + shown + " of " + total + " assets");
    }

    private void showStatus(String message) {
        statusLabel.setText(message);
    }

    private void showError(String message) {
        JOptionPane.showMessageDialog(this, message, "Error", JOptionPane.ERROR_MESSAGE);
    }

    private static Color rowBackground(boolean selected, int row) {
        if (selected) {
            return Theme.SELECTION;
        }
        return row % 2 == 0 ? Theme.SURFACE : Theme.ROW_ALT;
    }

    // =====================================================================
    // Table models and cell renderers
    // =====================================================================

    private class InfrastructureTableModel extends AbstractTableModel {
        private final String[] columns = {"ID", "Type", "Asset", "Location", "Condition", "Details",
                "Cost", "Status"};

        @Override
        public int getRowCount() {
            return items.size();
        }

        @Override
        public int getColumnCount() {
            return columns.length;
        }

        @Override
        public String getColumnName(int column) {
            return columns[column];
        }

        @Override
        public Class<?> getColumnClass(int column) {
            switch (column) {
                case 0:
                case 4:
                    return Integer.class;
                case 6:
                    return Double.class;
                case 7:
                    return Boolean.class;
                default:
                    return String.class;
            }
        }

        @Override
        public Object getValueAt(int row, int column) {
            Infrastructure item = items.get(row);
            switch (column) {
                case 0:
                    return item.getId();
                case 1:
                    return item.getType();
                case 2:
                    return item.getname();
                case 3:
                    return item.getlocation();
                case 4:
                    return item.getCondition();
                case 5:
                    return item.getDetails();
                case 6:
                    return item.calculateMaintenanceCost();
                default:
                    return item.isMaintenanceScheduled();
            }
        }
    }

    private class IssueTableModel extends AbstractTableModel {
        private final String[] columns = {"ID", "Asset", "Title", "Details", "Priority", "Status"};

        @Override
        public int getRowCount() {
            return issues.size();
        }

        @Override
        public int getColumnCount() {
            return columns.length;
        }

        @Override
        public String getColumnName(int column) {
            return columns[column];
        }

        @Override
        public Object getValueAt(int row, int column) {
            Issue issue = issues.get(row);
            switch (column) {
                case 0:
                    return "#" + issue.getIssueId();
                case 1:
                    return issue.getAssetName();
                case 2:
                    return issue.getTitle();
                case 3:
                    return issue.getDescription();
                case 4:
                    return issue.getPriority();
                default:
                    return issue.getStatus();
            }
        }
    }

    private static class HeaderRenderer extends DefaultTableCellRenderer {
        private final int rightAlignModelColumn;

        HeaderRenderer(int rightAlignModelColumn) {
            this.rightAlignModelColumn = rightAlignModelColumn;
        }

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                       boolean hasFocus, int row, int column) {
            String text = value == null ? "" : value.toString().toUpperCase();
            if (table.getRowSorter() != null) {
                List<? extends RowSorter.SortKey> keys = table.getRowSorter().getSortKeys();
                if (!keys.isEmpty() && keys.get(0).getColumn() == table.convertColumnIndexToModel(column)) {
                    text += keys.get(0).getSortOrder() == SortOrder.ASCENDING ? "  ▲" : "  ▼";
                }
            }
            super.getTableCellRendererComponent(table, text, false, false, row, column);
            setFont(Theme.font(Font.BOLD, 11));
            setForeground(Theme.MUTED);
            setBackground(Theme.SURFACE);
            boolean isRight = table.convertColumnIndexToModel(column) == rightAlignModelColumn;
            setHorizontalAlignment(isRight ? SwingConstants.RIGHT : SwingConstants.LEFT);
            setBorder(new CompoundBorder(new MatteBorder(0, 0, 1, 0, Theme.BORDER), new EmptyBorder(12, 12, 12, 12)));
            return this;
        }
    }

    private static class TextRenderer extends DefaultTableCellRenderer {
        private final int alignment;
        private final boolean bold;

        TextRenderer(int alignment, boolean bold) {
            this.alignment = alignment;
            this.bold = bold;
        }

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                       boolean hasFocus, int row, int column) {
            Object shown = value instanceof Double ? String.format("%,.0f", (Double) value) : value;
            super.getTableCellRendererComponent(table, shown, isSelected, false, row, column);
            setFont(Theme.font(bold ? Font.BOLD : Font.PLAIN, 14));
            setForeground(Theme.TEXT);
            setBackground(rowBackground(isSelected, row));
            setHorizontalAlignment(alignment);
            setBorder(new EmptyBorder(0, 12, 0, 12));
            return this;
        }
    }

    private static class NameRenderer extends DefaultTableCellRenderer {
        private final int locationModelColumn;
        private String location = "";

        NameRenderer(int locationModelColumn) {
            this.locationModelColumn = locationModelColumn;
        }

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                       boolean hasFocus, int row, int column) {
            super.getTableCellRendererComponent(table, value, isSelected, false, row, column);
            int modelRow = table.convertRowIndexToModel(row);
            location = String.valueOf(table.getModel().getValueAt(modelRow, locationModelColumn));
            setBackground(rowBackground(isSelected, row));
            return this;
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g2.setColor(getBackground());
            g2.fillRect(0, 0, getWidth(), getHeight());

            Font nameFont = Theme.font(Font.BOLD, 14);
            Font locationFont = Theme.font(Font.PLAIN, 12);
            FontMetrics nameMetrics = g2.getFontMetrics(nameFont);
            FontMetrics locationMetrics = g2.getFontMetrics(locationFont);
            int totalHeight = nameMetrics.getHeight() + locationMetrics.getHeight();
            int top = (getHeight() - totalHeight) / 2;

            g2.setFont(nameFont);
            g2.setColor(Theme.TEXT);
            g2.drawString(getText(), 12, top + nameMetrics.getAscent());
            g2.setFont(locationFont);
            g2.setColor(Theme.MUTED);
            g2.drawString(location, 12, top + nameMetrics.getHeight() + locationMetrics.getAscent());
            g2.dispose();
        }
    }

    private static class PillRenderer extends DefaultTableCellRenderer {
        private final Function<Object, String> textFor;
        private final Function<Object, Color> colorFor;
        private Color pillColor = Theme.MUTED;

        PillRenderer(Function<Object, String> textFor, Function<Object, Color> colorFor) {
            this.textFor = textFor;
            this.colorFor = colorFor;
        }

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                       boolean hasFocus, int row, int column) {
            super.getTableCellRendererComponent(table, textFor.apply(value), isSelected, false, row, column);
            pillColor = colorFor.apply(value);
            setFont(Theme.font(Font.BOLD, 12));
            setBackground(rowBackground(isSelected, row));
            return this;
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g2.setColor(getBackground());
            g2.fillRect(0, 0, getWidth(), getHeight());

            g2.setFont(getFont());
            FontMetrics fm = g2.getFontMetrics();
            int width = fm.stringWidth(getText()) + 20;
            int height = fm.getHeight() + 6;
            int x = 12;
            int y = (getHeight() - height) / 2;
            g2.setColor(Theme.tint(pillColor, 0.15));
            g2.fillRoundRect(x, y, width, height, height, height);
            g2.setColor(pillColor.darker());
            g2.drawString(getText(), x + 10, y + 3 + fm.getAscent());
            g2.dispose();
        }
    }

    private static class ConditionRenderer extends DefaultTableCellRenderer {
        private int condition;

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                       boolean hasFocus, int row, int column) {
            super.getTableCellRendererComponent(table, value, isSelected, false, row, column);
            condition = (Integer) value;
            setFont(Theme.font(Font.PLAIN, 13));
            setBackground(rowBackground(isSelected, row));
            return this;
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g2.setColor(getBackground());
            g2.fillRect(0, 0, getWidth(), getHeight());

            int barX = 12;
            int barWidth = 60;
            int barHeight = 8;
            int barY = (getHeight() - barHeight) / 2;
            Color color = Theme.conditionColor(condition);
            g2.setColor(Theme.BORDER);
            g2.fillRoundRect(barX, barY, barWidth, barHeight, barHeight, barHeight);
            g2.setColor(color);
            g2.fillRoundRect(barX, barY, barWidth * condition / 10, barHeight, barHeight, barHeight);

            g2.setFont(getFont());
            FontMetrics fm = g2.getFontMetrics();
            int textY = (getHeight() - fm.getHeight()) / 2 + fm.getAscent();
            g2.setColor(Theme.TEXT);
            g2.drawString(condition + "  " + Theme.conditionLabel(condition), barX + barWidth + 10, textY);
            g2.dispose();
        }
    }
}
