import javax.swing.*;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import java.awt.*;

public final class Theme {

    private Theme() {
    }

    public static final Color BACKGROUND = new Color(0xF3F5F9);
    public static final Color SURFACE = Color.WHITE;
    public static final Color HEADER = new Color(0x1E2A44);
    public static final Color HEADER_MUTED = new Color(0xA9B4CC);
    public static final Color TEXT = new Color(0x1F2937);
    public static final Color MUTED = new Color(0x6B7280);
    public static final Color BORDER = new Color(0xE2E6EE);
    public static final Color ROW_ALT = new Color(0xF8FAFC);
    public static final Color SELECTION = new Color(0xDBEAFE);
    public static final Color HOVER = new Color(0xF1F5F9);

    public static final Color PRIMARY = new Color(0x2563EB);
    public static final Color PRIMARY_DARK = new Color(0x1D4ED8);
    public static final Color DANGER = new Color(0xDC2626);
    public static final Color SUCCESS = new Color(0x16A34A);
    public static final Color WARNING = new Color(0xD97706);
    public static final Color PURPLE = new Color(0x7C3AED);
    public static final Color TEAL = new Color(0x0D9488);

    public static final String FONT_NAME = pickFontName();

    public static Font font(int style, int size) {
        return new Font(FONT_NAME, style, size);
    }

    private static String pickFontName() {
        String[] installed = GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames();
        for (String name : installed) {
            if (name.equals("Segoe UI")) {
                return name;
            }
        }
        return Font.SANS_SERIF;
    }

    public static Color typeColor(String type) {
        switch (type) {
            case "Road":
                return PRIMARY;
            case "Bridge":
                return PURPLE;
            case "Streetlight":
                return WARNING;
            case "SolarPanel":
                return SUCCESS;
            case "WaterPipe":
                return TEAL;
            case "TrafficSignal":
                return DANGER;
            default:
                return MUTED;
        }
    }

    public static Color priorityColor(String priority) {
        switch (priority) {
            case "High":
                return DANGER;
            case "Medium":
                return WARNING;
            default:
                return PRIMARY;
        }
    }

    public static Color issueStatusColor(String status) {
        switch (status) {
            case "Resolved":
                return SUCCESS;
            case "In Progress":
                return WARNING;
            default:
                return DANGER;
        }
    }

    public static Color conditionColor(int condition) {
        if (condition <= 3) {
            return DANGER;
        } else if (condition <= 6) {
            return WARNING;
        } else if (condition <= 8) {
            return SUCCESS;
        }
        return TEAL;
    }

    public static String conditionLabel(int condition) {
        if (condition <= 3) {
            return "Poor";
        } else if (condition <= 6) {
            return "Fair";
        } else if (condition <= 8) {
            return "Good";
        }
        return "Excellent";
    }

    public static Color tint(Color color, double amount) {
        int r = (int) (color.getRed() * amount + 255 * (1 - amount));
        int g = (int) (color.getGreen() * amount + 255 * (1 - amount));
        int b = (int) (color.getBlue() * amount + 255 * (1 - amount));
        return new Color(r, g, b);
    }

    public static JLabel heading(String text) {
        JLabel label = new JLabel(text);
        label.setFont(font(Font.BOLD, 17));
        label.setForeground(TEXT);
        return label;
    }

    public static JLabel hint(String text) {
        JLabel label = new JLabel(text);
        label.setFont(font(Font.PLAIN, 12));
        label.setForeground(MUTED);
        return label;
    }

    public static JLabel fieldLabel(String text) {
        JLabel label = new JLabel(text);
        label.setFont(font(Font.BOLD, 12));
        label.setForeground(TEXT);
        return label;
    }

    public static <T extends JComponent> T styleInput(T input) {
        input.setFont(font(Font.PLAIN, 14));
        input.setBackground(SURFACE);
        if (input instanceof JTextField) {
            input.setBorder(new CompoundBorder(new LineBorder(BORDER, 1, true), new EmptyBorder(7, 10, 7, 10)));
        }
        return input;
    }

    private static Graphics2D smooth(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        return g2;
    }

    public static class RoundedPanel extends JPanel {
        private static final int ARC = 16;

        public RoundedPanel(LayoutManager layout) {
            super(layout);
            setOpaque(false);
            setBackground(SURFACE);
            setBorder(new EmptyBorder(20, 20, 20, 20));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = smooth(g);
            g2.setColor(getBackground());
            g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, ARC, ARC);
            g2.setColor(BORDER);
            g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, ARC, ARC);
            g2.dispose();
        }
    }

    public static class StyledButton extends JButton {

        public enum Kind { PRIMARY, SECONDARY, DANGER, GHOST }

        private final Kind kind;

        public StyledButton(String text, Kind kind) {
            super(text);
            this.kind = kind;
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setOpaque(false);
            setRolloverEnabled(true);
            setFont(font(Font.BOLD, 13));
            setBorder(new EmptyBorder(8, 16, 8, 16));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setForeground(kind == Kind.SECONDARY ? TEXT : Color.WHITE);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = smooth(g);
            boolean hover = getModel().isRollover();
            boolean pressed = getModel().isPressed();
            Color fill;
            Color outline = null;
            switch (kind) {
                case PRIMARY:
                    fill = pressed ? PRIMARY_DARK.darker() : hover ? PRIMARY_DARK : PRIMARY;
                    break;
                case DANGER:
                    fill = pressed ? DANGER.darker().darker() : hover ? DANGER.darker() : DANGER;
                    break;
                case GHOST:
                    fill = new Color(255, 255, 255, pressed ? 70 : hover ? 50 : 28);
                    break;
                default:
                    fill = pressed ? BORDER : hover ? HOVER : SURFACE;
                    outline = BORDER;
            }
            g2.setColor(fill);
            g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 10, 10);
            if (outline != null) {
                g2.setColor(outline);
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 10, 10);
            }
            g2.dispose();
            super.paintComponent(g);
        }
    }

    public static class PlaceholderField extends JTextField {
        private final String placeholder;

        public PlaceholderField(String placeholder) {
            this.placeholder = placeholder;
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            if (getText().isEmpty()) {
                Graphics2D g2 = smooth(g);
                g2.setColor(MUTED);
                g2.setFont(getFont());
                Insets insets = getInsets();
                FontMetrics fm = g2.getFontMetrics();
                int y = (getHeight() - fm.getHeight()) / 2 + fm.getAscent();
                g2.drawString(placeholder, insets.left, y);
                g2.dispose();
            }
        }
    }

    public static class StatCard extends RoundedPanel {
        private final Color accent;
        private final JLabel value = new JLabel("-");
        private final JLabel caption = new JLabel(" ");

        public StatCard(String title, Color accent) {
            super(new BorderLayout(0, 4));
            this.accent = accent;
            setBorder(new EmptyBorder(12, 22, 12, 16));

            JLabel titleLabel = new JLabel(title.toUpperCase());
            titleLabel.setFont(font(Font.BOLD, 11));
            titleLabel.setForeground(MUTED);

            value.setFont(font(Font.BOLD, 22));
            value.setForeground(TEXT);

            caption.setFont(font(Font.PLAIN, 12));
            caption.setForeground(MUTED);

            add(titleLabel, BorderLayout.NORTH);
            add(value, BorderLayout.CENTER);
            add(caption, BorderLayout.SOUTH);
        }

        public void setValue(String valueText, String captionText) {
            value.setText(valueText);
            caption.setText(captionText);
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = smooth(g);
            g2.setColor(accent);
            g2.fillRoundRect(0, 12, 5, getHeight() - 24, 5, 5);
            g2.dispose();
        }
    }
}
