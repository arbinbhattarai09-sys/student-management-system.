package ui;

import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import javax.swing.*;

// A reusable column chart drawn with Java2D (no chart library needed)
public class BarChartPanel extends JPanel {

    // Colors from a colorblind-checked chart palette: [0] = light theme, [1] = dark theme
    static final Color[] SURFACE   = {new Color(0xFCFCFB), new Color(0x1A1A19)};
    static final Color[] INK       = {new Color(0x0B0B0B), new Color(0xF0EFEC)};
    static final Color[] SECONDARY = {new Color(0x52514E), new Color(0xC3C2B7)};
    static final Color[] MUTED     = {new Color(0x898781), new Color(0x898781)};
    static final Color[] GRID      = {new Color(0xE1E0D9), new Color(0x2C2C2A)};
    static final Color[] AXIS      = {new Color(0xC3C2B7), new Color(0x383835)};
    static final Color[] BORDER    = {new Color(11, 11, 11, 26), new Color(255, 255, 255, 26)};
    static final Color[] BAR       = {new Color(0x2A78D6), new Color(0x3987E5)};
    static final Color[] BAR_HOVER = {new Color(0x1C5CAB), new Color(0x6DA7EC)};

    private static final int MAX_BAR_WIDTH = 24;

    private final String title;
    private final String valueName; // shown in the tooltip, e.g. "Grades given"
    private final List<String> labels = new ArrayList<>();
    private final List<Integer> values = new ArrayList<>();
    private int hoverIndex = -1;

    // Plot area from the last paint, so the mouse can find which bar it is over
    private int plotLeft, plotTop, plotWidth, plotHeight;

    public BarChartPanel(String title, String valueName) {
        this.title = title;
        this.valueName = valueName;
        setPreferredSize(new Dimension(420, 300));
        setToolTipText(""); // turns tooltips on (the text comes from getToolTipText below)

        MouseAdapter hover = new MouseAdapter() {
            @Override
            public void mouseMoved(MouseEvent e) {
                int index = indexAt(e.getX(), e.getY());
                if (index != hoverIndex) {
                    hoverIndex = index;
                    repaint();
                }
            }

            @Override
            public void mouseExited(MouseEvent e) {
                hoverIndex = -1;
                repaint();
            }
        };
        addMouseListener(hover);
        addMouseMotionListener(hover);
    }

    // 0 = light theme, 1 = dark theme (decided from the app's background color)
    static int mode() {
        Color bg = UIManager.getColor("Panel.background");
        if (bg == null) return 0;
        double brightness = (0.299 * bg.getRed() + 0.587 * bg.getGreen() + 0.114 * bg.getBlue()) / 255.0;
        return brightness < 0.5 ? 1 : 0;
    }

    public void setData(Map<String, Integer> data) {
        labels.clear();
        values.clear();
        for (Map.Entry<String, Integer> entry : data.entrySet()) {
            labels.add(entry.getKey());
            values.add(entry.getValue());
        }
        hoverIndex = -1;
        repaint();
    }

    // Tooltip: the exact value of the bar under the mouse
    @Override
    public String getToolTipText(MouseEvent e) {
        int index = indexAt(e.getX(), e.getY());
        if (index < 0) return null;
        return labels.get(index) + "  -  " + valueName + ": " + values.get(index);
    }

    // Which bar is under the mouse? The whole column counts, not just the thin bar
    private int indexAt(int x, int y) {
        if (labels.isEmpty() || plotWidth <= 0) return -1;
        if (x < plotLeft || y < plotTop || y > plotTop + plotHeight + 24) return -1;
        int index = (int) ((x - plotLeft) / ((double) plotWidth / labels.size()));
        return index < labels.size() ? index : -1;
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        int m = mode();
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        int w = getWidth();
        int h = getHeight();

        // Card background with a hairline border
        g2.setColor(SURFACE[m]);
        g2.fillRoundRect(0, 0, w - 1, h - 1, 12, 12);
        g2.setColor(BORDER[m]);
        g2.drawRoundRect(0, 0, w - 1, h - 1, 12, 12);

        // Title (one data series needs no legend: the title says what is plotted)
        Font base = getFont();
        g2.setFont(base.deriveFont(Font.BOLD, 14f));
        g2.setColor(INK[m]);
        g2.drawString(title, 16, 28);

        int max = 0;
        for (int v : values) max = Math.max(max, v);
        if (max == 0) {
            g2.setFont(base.deriveFont(13f));
            g2.setColor(MUTED[m]);
            String msg = "No data yet";
            FontMetrics fm = g2.getFontMetrics();
            g2.drawString(msg, (w - fm.stringWidth(msg)) / 2, h / 2);
            plotWidth = 0;
            g2.dispose();
            return;
        }

        // Y axis in round numbers, about 4 steps
        int step = niceStep(max);
        int axisMax = ((max + step - 1) / step) * step;

        g2.setFont(base.deriveFont(11f));
        FontMetrics fm = g2.getFontMetrics();
        plotLeft = 16 + fm.stringWidth(String.valueOf(axisMax)) + 8;
        plotTop = 48;
        plotWidth = w - plotLeft - 16;
        plotHeight = h - plotTop - 36;
        if (plotWidth <= 0 || plotHeight <= 0) {
            g2.dispose();
            return;
        }
        int baseline = plotTop + plotHeight;

        // Gridlines and tick labels (thin and quiet, so the bars stand out)
        for (int v = 0; v <= axisMax; v += step) {
            int y = baseline - (int) Math.round((double) v / axisMax * plotHeight);
            if (v > 0) {
                g2.setColor(GRID[m]);
                g2.drawLine(plotLeft, y, plotLeft + plotWidth, y);
            }
            String tick = String.valueOf(v);
            g2.setColor(MUTED[m]);
            g2.drawString(tick, plotLeft - 8 - fm.stringWidth(tick), y + fm.getAscent() / 2 - 1);
        }

        // Bars: at most 24px wide, 4px rounded top, square at the baseline
        double slot = (double) plotWidth / labels.size();
        double barWidth = Math.min(MAX_BAR_WIDTH, slot * 0.6);
        for (int i = 0; i < labels.size(); i++) {
            double x = plotLeft + i * slot + (slot - barWidth) / 2;
            double barHeight = (double) values.get(i) / axisMax * plotHeight;
            if (barHeight > 0) {
                double top = baseline - barHeight;
                g2.setColor(i == hoverIndex ? BAR_HOVER[m] : BAR[m]);
                g2.fill(new RoundRectangle2D.Double(x, top, barWidth, barHeight, 8, 8));
                if (barHeight > 4) {
                    g2.fill(new Rectangle2D.Double(x, top + 4, barWidth, barHeight - 4)); // square bottom
                }
            }

            // Category name under the bar, shortened if it does not fit
            String label = fitText(labels.get(i), fm, (int) slot - 4);
            g2.setColor(SECONDARY[m]);
            int labelX = (int) Math.round(plotLeft + i * slot + (slot - fm.stringWidth(label)) / 2);
            g2.drawString(label, labelX, baseline + 18);
        }

        // Baseline drawn last, on top of the bar bottoms
        g2.setColor(AXIS[m]);
        g2.drawLine(plotLeft, baseline, plotLeft + plotWidth, baseline);
        g2.dispose();
    }

    // A round step (1, 2, 5, 10, 20, 50 ...) that gives about 4 gridlines
    private static int niceStep(int max) {
        double raw = max / 4.0;
        if (raw <= 1) return 1;
        double magnitude = Math.pow(10, Math.floor(Math.log10(raw)));
        double residual = raw / magnitude;
        double nice = residual <= 1 ? 1 : residual <= 2 ? 2 : residual <= 5 ? 5 : 10;
        return (int) (nice * magnitude);
    }

    // Shortens text with "..." so it fits in maxWidth pixels
    private static String fitText(String text, FontMetrics fm, int maxWidth) {
        if (fm.stringWidth(text) <= maxWidth) return text;
        while (text.length() > 1 && fm.stringWidth(text + "...") > maxWidth) {
            text = text.substring(0, text.length() - 1);
        }
        return text + "...";
    }
}