import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.*;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Interactive 3D Smart City Digital Twin (Drone Perspective).
 * Features 28 detailed 3D buildings with lit windows & rooftops, a river channel,
 * illuminated avenues, distinct 3D models for all 7 Infrastructure subclasses,
 * custom-painted dark buttons (Windows L&F safe), auto-orbit, 2D/3D toggle,
 * floating dark Inspector, and bottom asset card strip.
 */
public class City3DPanel extends JPanel {

    private static final Color BG_DARK = new Color(0x090D16);
    private static final Color CARD_DARK = new Color(0x161D2C);
    private static final Color CARD_SELECTED = new Color(0x1E293B);
    private static final Color BORDER_DARK = new Color(0x2A364F);
    private static final Color TEXT_LIGHT = new Color(0xF1F5F9);
    private static final Color TEXT_MUTED = new Color(0x94A3B8);
    private static final Color GLOW_BLUE = new Color(0x3B82F6);
    private static final Color GLOW_CYAN = new Color(0x06B6D4);
    private static final Color GLOW_RED = new Color(0xEF4444);
    private static final Color GLOW_AMBER = new Color(0xF59E0B);
    private static final Color GLOW_GREEN = new Color(0x10B981);

    private final List<Infrastructure> items;
    private final List<Issue> issues;
    private final Runnable onDataChanged;
    private final Runnable onLoadSample;

    private int selectedIndex = -1;
    private String filterMode = "All";

    // Drone camera state: looking DOWN onto the city from above
    private double yaw = Math.toRadians(36);
    private double pitch = Math.toRadians(34);
    private double zoom = 0.95;
    private boolean is2D = false;
    private boolean autoOrbit = false;
    private final Timer orbitTimer;

    private final Viewport3D viewport = new Viewport3D();
    private final JPanel bottomStrip = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 8));
    private final JLabel inspName = new JLabel("No asset selected");
    private final JLabel inspLocation = new JLabel("Click a 3D asset or card below");
    private final JLabel inspStatus = new JLabel("-");
    private final JLabel inspType = new JLabel("-");
    private final JLabel inspCondition = new JLabel("-");
    private final JLabel inspDetails = new JLabel("-");
    private final JLabel inspCost = new JLabel("-");
    private final JLabel inspMaint = new JLabel("-");
    private final AssetPreviewPanel previewPanel = new AssetPreviewPanel();
    private final ProfileChartPanel chartPanel = new ProfileChartPanel();
    private final DarkButton scheduleBtn = new DarkButton("Schedule Maintenance", GLOW_BLUE);
    private final DarkButton repairBtn = new DarkButton("Boost Condition (+2)", new Color(0x0F766E));
    private final DarkButton reportIssueBtn = new DarkButton("Report Issue", new Color(0x991B1B));

    public City3DPanel(List<Infrastructure> items, List<Issue> issues, Runnable onDataChanged, Runnable onLoadSample) {
        this.items = items;
        this.issues = issues;
        this.onDataChanged = onDataChanged;
        this.onLoadSample = onLoadSample;

        orbitTimer = new Timer(40, e -> {
            yaw += 0.008;
            viewport.repaint();
        });

        setLayout(new BorderLayout());
        setBackground(BG_DARK);

        add(buildTopBar(), BorderLayout.NORTH);
        add(buildCenterArea(), BorderLayout.CENTER);
        add(buildBottomStrip(), BorderLayout.SOUTH);

        refreshView();
    }

    private JPanel buildTopBar() {
        JPanel bar = new JPanel(new BorderLayout());
        bar.setBackground(new Color(0x0E1422));
        bar.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, BORDER_DARK));
        bar.setPreferredSize(new Dimension(100, 48));

        JLabel title = new JLabel("  Smart City 3D Digital Twin");
        title.setFont(Theme.font(Font.BOLD, 15));
        title.setForeground(TEXT_LIGHT);

        JPanel modes = new JPanel(new FlowLayout(FlowLayout.CENTER, 6, 8));
        modes.setOpaque(false);
        String[] modeNames = {"All", "Road", "Bridge", "Factory", "Streetlight", "SolarPanel", "WaterPipe", "TrafficSignal", "Need Repair"};
        List<DarkButton> modeButtons = new ArrayList<>();
        for (String m : modeNames) {
            DarkButton btn = new DarkButton(m, m.equals("All") ? GLOW_BLUE : new Color(0x1A2234));
            btn.setPadding(5, 11);
            modeButtons.add(btn);
            btn.addActionListener(e -> {
                filterMode = m;
                for (DarkButton b : modeButtons) {
                    b.setBaseColor(b == btn ? GLOW_BLUE : new Color(0x1A2234));
                }
                viewport.repaint();
            });
            modes.add(btn);
        }

        JPanel rightActions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 8));
        rightActions.setOpaque(false);
        DarkButton sampleBtn = new DarkButton("Load Sample City", GLOW_BLUE);
        sampleBtn.setPadding(5, 12);
        sampleBtn.addActionListener(e -> {
            if (onLoadSample != null) {
                onLoadSample.run();
            }
        });
        rightActions.add(sampleBtn);

        bar.add(title, BorderLayout.WEST);
        bar.add(modes, BorderLayout.CENTER);
        bar.add(rightActions, BorderLayout.EAST);
        return bar;
    }

    private JPanel buildCenterArea() {
        JPanel center = new JPanel(new BorderLayout());
        center.setBackground(BG_DARK);

        JPanel inspector = buildInspector();
        JPanel rightControls = buildRightControls();

        JLayeredPane layered = new JLayeredPane() {
            @Override
            public void doLayout() {
                int w = getWidth();
                int h = getHeight();
                viewport.setBounds(0, 0, w, h);
                inspector.setBounds(14, 14, 290, Math.max(220, h - 28));
                rightControls.setBounds(w - 64, h - 236, 50, 222);
            }
        };
        layered.add(viewport, JLayeredPane.DEFAULT_LAYER);
        layered.add(inspector, JLayeredPane.PALETTE_LAYER);
        layered.add(rightControls, JLayeredPane.PALETTE_LAYER);

        center.add(layered, BorderLayout.CENTER);
        return center;
    }

    private JPanel buildInspector() {
        JPanel card = new JPanel();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBackground(new Color(17, 23, 36, 240));
        card.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(BORDER_DARK, 1, true),
                new EmptyBorder(14, 14, 14, 14)));

        inspName.setFont(Theme.font(Font.BOLD, 15));
        inspName.setForeground(TEXT_LIGHT);
        inspName.setAlignmentX(Component.LEFT_ALIGNMENT);

        inspLocation.setFont(Theme.font(Font.PLAIN, 12));
        inspLocation.setForeground(TEXT_MUTED);
        inspLocation.setAlignmentX(Component.LEFT_ALIGNMENT);

        previewPanel.setAlignmentX(Component.LEFT_ALIGNMENT);
        previewPanel.setMaximumSize(new Dimension(265, 95));
        previewPanel.setPreferredSize(new Dimension(265, 95));

        JPanel detailsGrid = new JPanel(new GridLayout(6, 2, 6, 5));
        detailsGrid.setOpaque(false);
        detailsGrid.setAlignmentX(Component.LEFT_ALIGNMENT);
        detailsGrid.setMaximumSize(new Dimension(265, 140));

        addDetailRow(detailsGrid, "Status", inspStatus);
        addDetailRow(detailsGrid, "Type", inspType);
        addDetailRow(detailsGrid, "Condition", inspCondition);
        addDetailRow(detailsGrid, "Spec", inspDetails);
        addDetailRow(detailsGrid, "Est. Cost", inspCost);
        addDetailRow(detailsGrid, "Maintenance", inspMaint);

        JLabel chartTitle = new JLabel("HEALTH & LOAD PROFILE");
        chartTitle.setFont(Theme.font(Font.BOLD, 10));
        chartTitle.setForeground(TEXT_MUTED);
        chartTitle.setAlignmentX(Component.LEFT_ALIGNMENT);

        chartPanel.setAlignmentX(Component.LEFT_ALIGNMENT);
        chartPanel.setMaximumSize(new Dimension(265, 65));
        chartPanel.setPreferredSize(new Dimension(265, 65));

        scheduleBtn.setAlignmentX(Component.LEFT_ALIGNMENT);
        scheduleBtn.setMaximumSize(new Dimension(265, 32));
        scheduleBtn.addActionListener(e -> {
            if (selectedIndex >= 0 && selectedIndex < items.size()) {
                items.get(selectedIndex).scheduleMaintenance();
                refreshView();
                if (onDataChanged != null) {
                    onDataChanged.run();
                }
            }
        });

        repairBtn.setAlignmentX(Component.LEFT_ALIGNMENT);
        repairBtn.setMaximumSize(new Dimension(265, 32));
        repairBtn.addActionListener(e -> {
            if (selectedIndex >= 0 && selectedIndex < items.size()) {
                Infrastructure item = items.get(selectedIndex);
                item.setCondition(Math.min(10, item.getCondition() + 2));
                refreshView();
                if (onDataChanged != null) {
                    onDataChanged.run();
                }
            }
        });

        reportIssueBtn.setAlignmentX(Component.LEFT_ALIGNMENT);
        reportIssueBtn.setMaximumSize(new Dimension(265, 32));
        reportIssueBtn.addActionListener(e -> {
            if (selectedIndex >= 0 && selectedIndex < items.size()) {
                Infrastructure item = items.get(selectedIndex);
                String title = JOptionPane.showInputDialog(this,
                        "Issue title for " + item.getname() + ":",
                        "Report Issue in 3D View", JOptionPane.PLAIN_MESSAGE);
                if (title != null && !title.trim().isEmpty()) {
                    issues.add(new Issue(item.getname(), title.trim(), "Reported from 3D Digital Twin", "High"));
                    refreshView();
                    if (onDataChanged != null) {
                        onDataChanged.run();
                    }
                }
            }
        });

        card.add(inspName);
        card.add(Box.createVerticalStrut(3));
        card.add(inspLocation);
        card.add(Box.createVerticalStrut(8));
        card.add(previewPanel);
        card.add(Box.createVerticalStrut(10));
        card.add(detailsGrid);
        card.add(Box.createVerticalStrut(10));
        card.add(chartTitle);
        card.add(Box.createVerticalStrut(4));
        card.add(chartPanel);
        card.add(Box.createVerticalGlue());
        card.add(scheduleBtn);
        card.add(Box.createVerticalStrut(6));
        card.add(repairBtn);
        card.add(Box.createVerticalStrut(6));
        card.add(reportIssueBtn);
        return card;
    }

    private void addDetailRow(JPanel grid, String label, JLabel valueLabel) {
        JLabel k = new JLabel(label);
        k.setFont(Theme.font(Font.PLAIN, 12));
        k.setForeground(TEXT_MUTED);
        valueLabel.setFont(Theme.font(Font.BOLD, 12));
        valueLabel.setForeground(TEXT_LIGHT);
        valueLabel.setHorizontalAlignment(SwingConstants.RIGHT);
        grid.add(k);
        grid.add(valueLabel);
    }

    private JPanel buildRightControls() {
        JPanel box = new JPanel(new GridLayout(5, 1, 0, 6));
        box.setOpaque(false);

        DarkButton zoomIn = new DarkButton("+", CARD_DARK);
        DarkButton zoomOut = new DarkButton("-", CARD_DARK);
        DarkButton toggle2D = new DarkButton("2D", CARD_DARK);
        DarkButton orbitBtn = new DarkButton("Orbit", CARD_DARK);
        DarkButton reset = new DarkButton("Reset", CARD_DARK);

        zoomIn.setToolTipText("Zoom in");
        zoomOut.setToolTipText("Zoom out");
        toggle2D.setToolTipText("Toggle 2D / 3D drone camera");
        orbitBtn.setToolTipText("Toggle automatic 3D rotation");
        reset.setToolTipText("Reset camera angle");

        zoomIn.addActionListener(e -> {
            zoom = Math.min(2.4, zoom * 1.18);
            viewport.repaint();
        });
        zoomOut.addActionListener(e -> {
            zoom = Math.max(0.45, zoom / 1.18);
            viewport.repaint();
        });
        toggle2D.addActionListener(e -> {
            is2D = !is2D;
            toggle2D.setText(is2D ? "3D" : "2D");
            pitch = is2D ? Math.toRadians(86) : Math.toRadians(34);
            viewport.repaint();
        });
        orbitBtn.addActionListener(e -> {
            autoOrbit = !autoOrbit;
            if (autoOrbit) {
                orbitTimer.start();
                orbitBtn.setBaseColor(GLOW_BLUE);
            } else {
                orbitTimer.stop();
                orbitBtn.setBaseColor(CARD_DARK);
            }
        });
        reset.addActionListener(e -> {
            autoOrbit = false;
            orbitTimer.stop();
            orbitBtn.setBaseColor(CARD_DARK);
            yaw = Math.toRadians(36);
            pitch = Math.toRadians(34);
            zoom = 0.95;
            is2D = false;
            toggle2D.setText("2D");
            viewport.repaint();
        });

        box.add(zoomIn);
        box.add(zoomOut);
        box.add(toggle2D);
        box.add(orbitBtn);
        box.add(reset);
        return box;
    }

    private JScrollPane buildBottomStrip() {
        bottomStrip.setBackground(new Color(0x0E1422));
        JScrollPane scroll = new JScrollPane(bottomStrip,
                ScrollPaneConstants.VERTICAL_SCROLLBAR_NEVER,
                ScrollPaneConstants.HORIZONTAL_SCROLLBAR_AS_NEEDED);
        scroll.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, BORDER_DARK));
        scroll.setPreferredSize(new Dimension(100, 108));
        scroll.getHorizontalScrollBar().setUnitIncrement(16);
        return scroll;
    }

    public void refreshView() {
        if (items.isEmpty()) {
            selectedIndex = -1;
        } else if (selectedIndex < 0 || selectedIndex >= items.size()) {
            selectedIndex = 0;
        }
        updateInspector();
        rebuildBottomStrip();
        viewport.repaint();
    }

    private void updateInspector() {
        boolean hasSelection = (selectedIndex >= 0 && selectedIndex < items.size());
        scheduleBtn.setEnabled(hasSelection);
        repairBtn.setEnabled(hasSelection);
        reportIssueBtn.setEnabled(hasSelection);

        if (!hasSelection) {
            inspName.setText("No assets loaded");
            inspLocation.setText("Click 'Load Sample City' top-right");
            inspStatus.setText("-");
            inspType.setText("-");
            inspCondition.setText("-");
            inspDetails.setText("-");
            inspCost.setText("-");
            inspMaint.setText("-");
            previewPanel.repaint();
            chartPanel.repaint();
            return;
        }
        Infrastructure item = items.get(selectedIndex);
        boolean needsRepair = item.getCondition() <= 4 || hasOpenIssue(item.getname());
        inspName.setText("#" + item.getId() + "  " + item.getname());
        inspLocation.setText(item.getlocation());
        inspStatus.setText(needsRepair ? "Need Repair" : "Operational");
        inspStatus.setForeground(needsRepair ? GLOW_RED : GLOW_GREEN);
        inspType.setText(item.getType());
        inspCondition.setText(item.getCondition() + " / 10 (" + Theme.conditionLabel(item.getCondition()) + ")");
        inspCondition.setForeground(needsRepair ? GLOW_RED : GLOW_CYAN);
        inspDetails.setText(item.getDetails());
        inspCost.setText(String.format("%,.0f", item.calculateMaintenanceCost()));
        inspMaint.setText(item.isMaintenanceScheduled() ? "Scheduled" : "Pending");
        inspMaint.setForeground(item.isMaintenanceScheduled() ? GLOW_GREEN : GLOW_AMBER);
        scheduleBtn.setEnabled(!item.isMaintenanceScheduled());
        repairBtn.setEnabled(item.getCondition() < 10);
        previewPanel.repaint();
        chartPanel.repaint();
    }

    private void rebuildBottomStrip() {
        bottomStrip.removeAll();
        for (int i = 0; i < items.size(); i++) {
            final int idx = i;
            Infrastructure item = items.get(i);
            boolean selected = (i == selectedIndex);
            boolean needsRepair = item.getCondition() <= 4 || hasOpenIssue(item.getname());

            JPanel card = new JPanel(new BorderLayout(0, 4));
            card.setPreferredSize(new Dimension(210, 82));
            card.setBackground(selected ? CARD_SELECTED : CARD_DARK);
            card.setBorder(BorderFactory.createCompoundBorder(
                    new LineBorder(selected ? GLOW_BLUE : BORDER_DARK, selected ? 2 : 1, true),
                    new EmptyBorder(8, 10, 8, 10)));
            card.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

            JLabel top = new JLabel("● " + item.getname());
            top.setFont(Theme.font(Font.BOLD, 12));
            top.setForeground(needsRepair ? GLOW_RED : TEXT_LIGHT);

            JLabel mid = new JLabel(item.getlocation());
            mid.setFont(Theme.font(Font.PLAIN, 11));
            mid.setForeground(TEXT_MUTED);

            JLabel bot = new JLabel(item.getType() + "  •  Cond: " + item.getCondition() + "/10");
            bot.setFont(Theme.font(Font.PLAIN, 11));
            bot.setForeground(GLOW_CYAN);

            card.add(top, BorderLayout.NORTH);
            card.add(mid, BorderLayout.CENTER);
            card.add(bot, BorderLayout.SOUTH);

            card.addMouseListener(new MouseAdapter() {
                @Override
                public void mouseClicked(MouseEvent e) {
                    selectedIndex = idx;
                    refreshView();
                }
            });
            bottomStrip.add(card);
        }
        bottomStrip.revalidate();
        bottomStrip.repaint();
    }

    private boolean hasOpenIssue(String assetName) {
        for (Issue issue : issues) {
            if (issue.getAssetName().equalsIgnoreCase(assetName) && !"Resolved".equals(issue.getStatus())) {
                return true;
            }
        }
        return false;
    }

    private Color assetGlowColor(Infrastructure item) {
        if (item.getCondition() <= 4 || hasOpenIssue(item.getname())) {
            return GLOW_RED;
        }
        if (item.getCondition() <= 6) {
            return GLOW_AMBER;
        }
        return GLOW_BLUE;
    }

    /** Custom-painted dark button so Windows Look & Feel never overrides the background to white. */
    private static class DarkButton extends JButton {
        private Color baseColor;
        private int padV = 6;
        private int padH = 8;

        DarkButton(String text, Color baseColor) {
            super(text);
            this.baseColor = baseColor;
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setOpaque(false);
            setRolloverEnabled(true);
            setFont(Theme.font(Font.BOLD, 11));
            setForeground(TEXT_LIGHT);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setBorder(new EmptyBorder(padV, padH, padV, padH));
        }

        void setBaseColor(Color c) {
            this.baseColor = c;
            repaint();
        }

        void setPadding(int v, int h) {
            this.padV = v;
            this.padH = h;
            setBorder(new EmptyBorder(v, h, v, h));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            Color fill = baseColor;
            if (!isEnabled()) {
                fill = new Color(0x141A26);
            } else if (getModel().isPressed()) {
                fill = baseColor.darker();
            } else if (getModel().isRollover()) {
                fill = baseColor.brighter();
            }
            g2.setColor(fill);
            g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 8, 8);
            g2.setColor(BORDER_DARK);
            g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 8, 8);
            g2.dispose();
            setForeground(isEnabled() ? TEXT_LIGHT : TEXT_MUTED);
            super.paintComponent(g);
        }
    }

    private class Viewport3D extends JPanel {
        private Point lastDrag;
        private final List<Point2D.Double> projectedPins = new ArrayList<>();
        private final List<Integer> projectedAssetIndices = new ArrayList<>();

        private final double[][] cityBlocks = {
                {-320, -260, 70, 65, 95},  {-220, -265, 80, 60, 145}, {-115, -260, 70, 70, 110},
                {90, -265, 85, 65, 165},   {205, -260, 75, 70, 120},  {310, -255, 70, 65, 85},
                {-320, -155, 75, 70, 130}, {-220, -160, 80, 65, 180}, {-115, -155, 70, 65, 95},
                {95, -160, 90, 70, 150},   {210, -155, 75, 75, 115},  {315, -150, 70, 65, 100},
                {-320, -50, 70, 70, 105},  {-215, -45, 75, 70, 140},  {-110, -45, 65, 65, 75},
                {100, -45, 85, 75, 195},   {215, -45, 70, 70, 130},   {315, -45, 70, 65, 90},
                {-315, 95, 80, 65, 115},   {-205, 100, 75, 75, 160},  {-100, 95, 70, 65, 85},
                {105, 95, 85, 70, 155},    {215, 100, 75, 70, 110},   {315, 95, 65, 70, 80},
                {-270, 215, 85, 65, 125},  {-145, 220, 90, 65, 170},  {115, 215, 85, 70, 135},
                {235, 215, 80, 65, 100}
        };

        Viewport3D() {
            setBackground(BG_DARK);
            addMouseListener(new MouseAdapter() {
                @Override
                public void mousePressed(MouseEvent e) {
                    lastDrag = e.getPoint();
                }

                @Override
                public void mouseClicked(MouseEvent e) {
                    for (int i = 0; i < projectedPins.size(); i++) {
                        Point2D.Double p = projectedPins.get(i);
                        if (p.distance(e.getPoint()) <= 22) {
                            selectedIndex = projectedAssetIndices.get(i);
                            refreshView();
                            return;
                        }
                    }
                }
            });
            addMouseMotionListener(new MouseMotionAdapter() {
                @Override
                public void mouseDragged(MouseEvent e) {
                    if (lastDrag != null) {
                        int dx = e.getX() - lastDrag.x;
                        int dy = e.getY() - lastDrag.y;
                        yaw += dx * 0.008;
                        if (!is2D) {
                            pitch = Math.max(Math.toRadians(14), Math.min(Math.toRadians(80), pitch + dy * 0.006));
                        }
                        lastDrag = e.getPoint();
                        repaint();
                    }
                }
            });
            addMouseWheelListener(e -> {
                double factor = e.getWheelRotation() < 0 ? 1.1 : 0.9;
                zoom = Math.max(0.45, Math.min(2.4, zoom * factor));
                repaint();
            });
        }

        private Point2D.Double project(double x, double y, double z, int cx, int cy) {
            double cosY = Math.cos(yaw);
            double sinY = Math.sin(yaw);
            double rx = x * cosY - z * sinY;
            double rz = x * sinY + z * cosY;

            double cosP = Math.cos(pitch);
            double sinP = Math.sin(pitch);
            double ry = y * cosP + rz * sinP;
            double depth = rz * cosP - y * sinP;

            double perspective = 1100.0 / (1100.0 - depth);
            double sx = cx + rx * zoom * perspective;
            double sy = cy - ry * zoom * perspective;
            return new Point2D.Double(sx, sy);
        }

        private double depthOf(double x, double y, double z) {
            double rz = x * Math.sin(yaw) + z * Math.cos(yaw);
            return rz * Math.cos(pitch) - y * Math.sin(pitch);
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

            int w = getWidth();
            int h = getHeight();
            int cx = w / 2 + 125;
            int cy = h / 2 + 45;

            RadialGradientPaint bgGlow = new RadialGradientPaint(
                    new Point2D.Float(cx, cy), Math.max(w, h) * 0.7f,
                    new float[]{0f, 1f},
                    new Color[]{new Color(0x16223B), BG_DARK});
            g2.setPaint(bgGlow);
            g2.fillRect(0, 0, w, h);

            g2.setStroke(new BasicStroke(1f));
            g2.setColor(new Color(255, 255, 255, 16));
            for (int gx = -380; gx <= 380; gx += 50) {
                g2.draw(new Line2D.Double(project(gx, 0, -310, cx, cy), project(gx, 0, 310, cx, cy)));
            }
            for (int gz = -300; gz <= 300; gz += 50) {
                g2.draw(new Line2D.Double(project(-380, 0, gz, cx, cy), project(380, 0, gz, cx, cy)));
            }

            drawGroundStrip(g2, -25, -310, 35, 310, new Color(14, 116, 144, 110), cx, cy);

            drawAvenue(g2, -380, -100, 380, -100, cx, cy);
            drawAvenue(g2, -380, 30, 380, 30, cx, cy);
            drawAvenue(g2, -380, 160, 380, 160, cx, cy);
            drawAvenue(g2, -165, -310, -165, 310, cx, cy);
            drawAvenue(g2, 160, -310, 160, 310, cx, cy);

            List<double[]> sortedBlocks = new ArrayList<>();
            for (double[] b : cityBlocks) {
                sortedBlocks.add(b);
            }
            sortedBlocks.sort(Comparator.comparingDouble((double[] b) -> depthOf(b[0], b[4] / 2, b[1])));
            for (double[] b : sortedBlocks) {
                drawBuilding(g2, b[0], b[1], b[2], b[3], b[4], cx, cy);
            }

            projectedPins.clear();
            projectedAssetIndices.clear();
            for (int i = 0; i < items.size(); i++) {
                Infrastructure item = items.get(i);
                if (!matchesFilter(item)) {
                    continue;
                }
                double[] pos = assetWorldPosition(item, i);
                double ax = pos[0];
                double az = pos[1];
                Color glow = assetGlowColor(item);
                boolean isSel = (i == selectedIndex);

                double pinHeight = drawAssetModel3D(g2, item, ax, az, glow, isSel, cx, cy);

                Point2D.Double basePt = project(ax, 0, az, cx, cy);
                Point2D.Double topPt = project(ax, pinHeight, az, cx, cy);

                if (isSel) {
                    g2.setColor(new Color(glow.getRed(), glow.getGreen(), glow.getBlue(), 52));
                    g2.fill(new Ellipse2D.Double(basePt.x - 28, basePt.y - 14, 56, 28));
                    g2.setColor(glow);
                    g2.setStroke(new BasicStroke(1.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 0, new float[]{4, 4}, 0));
                    g2.draw(new Ellipse2D.Double(basePt.x - 28, basePt.y - 14, 56, 28));
                }

                int r = isSel ? 9 : 6;
                g2.setColor(new Color(glow.getRed(), glow.getGreen(), glow.getBlue(), 85));
                g2.fill(new Ellipse2D.Double(topPt.x - r * 2, topPt.y - r * 2, r * 4, r * 4));
                g2.setColor(glow);
                g2.fill(new Ellipse2D.Double(topPt.x - r, topPt.y - r, r * 2, r * 2));
                g2.setColor(Color.WHITE);
                g2.fill(new Ellipse2D.Double(topPt.x - 2.5, topPt.y - 2.5, 5, 5));

                if (isSel) {
                    String tag = item.getType() + ": " + item.getname();
                    g2.setFont(Theme.font(Font.BOLD, 11));
                    FontMetrics fm = g2.getFontMetrics();
                    int tw = fm.stringWidth(tag) + 14;
                    g2.setColor(new Color(15, 23, 42, 235));
                    g2.fillRoundRect((int) topPt.x + 12, (int) topPt.y - 12, tw, 22, 8, 8);
                    g2.setColor(glow);
                    g2.drawRoundRect((int) topPt.x + 12, (int) topPt.y - 12, tw, 22, 8, 8);
                    g2.setColor(TEXT_LIGHT);
                    g2.drawString(tag, (int) topPt.x + 19, (int) topPt.y + 3);
                }

                projectedPins.add(topPt);
                projectedAssetIndices.add(i);
            }

            g2.dispose();
        }

        private double[] assetWorldPosition(Infrastructure item, int index) {
            if (item instanceof Bridge) {
                return new double[]{5, -100 + ((index * 130) % 260)};
            }
            if (item instanceof Road) {
                return new double[]{-165 + ((index * 90) % 240), 30};
            }
            if (item instanceof Factory) {
                return new double[]{250, -110 + ((index * 85) % 220)};
            }
            if (item instanceof TrafficSignal) {
                return new double[]{-165, 30 + ((index * 130) % 130)};
            }
            if (item instanceof WaterPipe) {
                return new double[]{-65, -180 + ((index * 95) % 340)};
            }
            if (item instanceof SolarPanel) {
                return new double[]{100, -45 + ((index * 75) % 140)};
            }
            return new double[]{-260 + ((index * 85) % 420), -100 + ((index % 2) * 130)};
        }

        private double drawAssetModel3D(Graphics2D g2, Infrastructure item, double ax, double az,
                                        Color glow, boolean isSel, int cx, int cy) {
            if (item instanceof Bridge) {
                drawBox3D(g2, ax, 8, az, 80, 26, 12, new Color(0x475569), new Color(0x334155), glow, false, cx, cy);
                return 34;
            }
            if (item instanceof Road) {
                drawGroundStrip(g2, ax - 38, az - 12, ax + 38, az + 12, new Color(59, 130, 246, 125), cx, cy);
                return 26;
            }
            if (item instanceof Factory) {
                drawBox3D(g2, ax, 0, az, 46, 36, 34, new Color(0x334155), new Color(0x1E293B), glow, true, cx, cy);
                drawBox3D(g2, ax - 12, 34, az - 6, 8, 8, 22, new Color(0x475569), new Color(0x334155), glow, false, cx, cy);
                return 66;
            }
            if (item instanceof SolarPanel) {
                drawBox3D(g2, ax, 0, az, 36, 24, 14, new Color(0x1D4ED8), new Color(0x1E3A8A), GLOW_CYAN, false, cx, cy);
                return 30;
            }
            if (item instanceof WaterPipe) {
                Point2D.Double p1 = project(ax, 10, az - 24, cx, cy);
                Point2D.Double p2 = project(ax, 10, az + 24, cx, cy);
                g2.setStroke(new BasicStroke(isSel ? 7f : 5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g2.setColor(GLOW_CYAN);
                g2.draw(new Line2D.Double(p1, p2));
                return 28;
            }
            if (item instanceof TrafficSignal) {
                Point2D.Double base = project(ax, 0, az, cx, cy);
                Point2D.Double top = project(ax, 40, az, cx, cy);
                g2.setStroke(new BasicStroke(3f));
                g2.setColor(TEXT_MUTED);
                g2.draw(new Line2D.Double(base, top));
                return 44;
            }
            Point2D.Double base = project(ax, 0, az, cx, cy);
            Point2D.Double top = project(ax, 40, az, cx, cy);
            g2.setColor(new Color(glow.getRed(), glow.getGreen(), glow.getBlue(), 38));
            g2.fill(new Ellipse2D.Double(base.x - 16, base.y - 8, 32, 16));
            g2.setStroke(new BasicStroke(2.2f));
            g2.setColor(new Color(0x94A3B8));
            g2.draw(new Line2D.Double(base, top));
            return 44;
        }

        private boolean matchesFilter(Infrastructure item) {
            if ("All".equals(filterMode)) {
                return true;
            }
            if ("Need Repair".equals(filterMode)) {
                return item.getCondition() <= 4 || hasOpenIssue(item.getname());
            }
            return item.getType().equals(filterMode);
        }

        private void drawGroundStrip(Graphics2D g2, double x1, double z1, double x2, double z2, Color fill, int cx, int cy) {
            Point2D.Double p1 = project(x1, 0, z1, cx, cy);
            Point2D.Double p2 = project(x2, 0, z1, cx, cy);
            Point2D.Double p3 = project(x2, 0, z2, cx, cy);
            Point2D.Double p4 = project(x1, 0, z2, cx, cy);
            Path2D.Double poly = new Path2D.Double();
            poly.moveTo(p1.x, p1.y);
            poly.lineTo(p2.x, p2.y);
            poly.lineTo(p3.x, p3.y);
            poly.lineTo(p4.x, p4.y);
            poly.closePath();
            g2.setColor(fill);
            g2.fill(poly);
        }

        private void drawAvenue(Graphics2D g2, double x1, double z1, double x2, double z2, int cx, int cy) {
            Point2D.Double p1 = project(x1, 0, z1, cx, cy);
            Point2D.Double p2 = project(x2, 0, z2, cx, cy);
            g2.setStroke(new BasicStroke(11f));
            g2.setColor(new Color(26, 35, 52, 220));
            g2.draw(new Line2D.Double(p1, p2));
            g2.setStroke(new BasicStroke(1.2f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_BEVEL, 0, new float[]{8, 8}, 0));
            g2.setColor(new Color(59, 130, 246, 95));
            g2.draw(new Line2D.Double(p1, p2));
        }

        private void drawBuilding(Graphics2D g2, double x, double z, double bw, double bd, double bh, int cx, int cy) {
            drawBox3D(g2, x, 0, z, bw, bd, bh, new Color(0x1D273B), new Color(0x131A29), new Color(148, 163, 184, 55), true, cx, cy);
        }

        private void drawBox3D(Graphics2D g2, double x, double y0, double z, double bw, double bd, double bh,
                               Color wallA, Color wallB, Color edgeColor, boolean litWindows, int cx, int cy) {
            double hw = bw / 2.0;
            double hd = bd / 2.0;
            double[][] baseCorners = {{x - hw, z - hd}, {x + hw, z - hd}, {x + hw, z + hd}, {x - hw, z + hd}};
            Point2D.Double[] b = new Point2D.Double[4];
            Point2D.Double[] t = new Point2D.Double[4];
            for (int i = 0; i < 4; i++) {
                b[i] = project(baseCorners[i][0], y0, baseCorners[i][1], cx, cy);
                t[i] = project(baseCorners[i][0], y0 + bh, baseCorners[i][1], cx, cy);
            }

            Integer[] faceOrder = {0, 1, 2, 3};
            java.util.Arrays.sort(faceOrder, Comparator.comparingDouble(f -> {
                int i1 = f;
                int i2 = (f + 1) % 4;
                double mx = (baseCorners[i1][0] + baseCorners[i2][0]) / 2.0;
                double mz = (baseCorners[i1][1] + baseCorners[i2][1]) / 2.0;
                return depthOf(mx, y0 + bh / 2.0, mz);
            }));

            g2.setStroke(new BasicStroke(1f));
            for (int f : faceOrder) {
                int i1 = f;
                int i2 = (f + 1) % 4;
                Path2D.Double poly = new Path2D.Double();
                poly.moveTo(b[i1].x, b[i1].y);
                poly.lineTo(b[i2].x, b[i2].y);
                poly.lineTo(t[i2].x, t[i2].y);
                poly.lineTo(t[i1].x, t[i1].y);
                poly.closePath();
                g2.setColor(f % 2 == 0 ? wallA : wallB);
                g2.fill(poly);
                g2.setColor(edgeColor);
                g2.draw(poly);

                if (litWindows && bh >= 70) {
                    g2.setColor(new Color(148, 197, 255, 48));
                    for (double wy = y0 + 18; wy < y0 + bh - 12; wy += 18) {
                        Point2D.Double w1 = project(baseCorners[i1][0] * 0.92 + baseCorners[i2][0] * 0.08, wy,
                                baseCorners[i1][1] * 0.92 + baseCorners[i2][1] * 0.08, cx, cy);
                        Point2D.Double w2 = project(baseCorners[i1][0] * 0.08 + baseCorners[i2][0] * 0.92, wy,
                                baseCorners[i1][1] * 0.08 + baseCorners[i2][1] * 0.92, cx, cy);
                        g2.draw(new Line2D.Double(w1, w2));
                    }
                }
            }

            Path2D.Double roof = new Path2D.Double();
            roof.moveTo(t[0].x, t[0].y);
            roof.lineTo(t[1].x, t[1].y);
            roof.lineTo(t[2].x, t[2].y);
            roof.lineTo(t[3].x, t[3].y);
            roof.closePath();
            g2.setColor(wallA.brighter());
            g2.fill(roof);
            g2.setColor(edgeColor);
            g2.draw(roof);
        }
    }

    private class AssetPreviewPanel extends JPanel {
        AssetPreviewPanel() {
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int w = getWidth();
            int h = getHeight();
            g2.setColor(new Color(0x0E131F));
            g2.fillRoundRect(0, 0, w - 1, h - 1, 10, 10);
            g2.setColor(BORDER_DARK);
            g2.drawRoundRect(0, 0, w - 1, h - 1, 10, 10);

            if (selectedIndex >= 0 && selectedIndex < items.size()) {
                Infrastructure item = items.get(selectedIndex);
                Color glow = assetGlowColor(item);
                g2.setColor(new Color(glow.getRed(), glow.getGreen(), glow.getBlue(), 45));
                g2.fillOval(w / 2 - 32, 12, 64, 64);
                g2.setStroke(new BasicStroke(3.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g2.setColor(new Color(0x64748B));
                g2.drawLine(w / 2 - 12, h - 14, w / 2 - 12, 22);
                g2.drawLine(w / 2 - 12, 22, w / 2 + 16, 22);
                g2.setColor(glow);
                g2.fillRoundRect(w / 2 + 6, 18, 22, 8, 4, 4);
            }
            g2.dispose();
        }
    }

    private class ProfileChartPanel extends JPanel {
        ProfileChartPanel() {
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int w = getWidth();
            int h = getHeight();
            int cond = (selectedIndex >= 0 && selectedIndex < items.size())
                    ? items.get(selectedIndex).getCondition() : 5;
            int[] bars = {Math.max(2, cond - 1), cond, Math.min(10, cond + 1), cond, Math.max(1, cond - 2), cond};
            int bw = (w - 20) / bars.length;
            for (int i = 0; i < bars.length; i++) {
                int bh = (int) ((bars[i] / 10.0) * (h - 12));
                int x = 10 + i * bw + 3;
                int y = h - bh - 4;
                g2.setColor(new Color(59, 130, 246, 165));
                g2.fillRoundRect(x, y, bw - 8, bh, 4, 4);
            }
            g2.dispose();
        }
    }
}
