import javax.imageio.ImageIO;
import javax.swing.*;
import java.awt.*;
import java.awt.geom.Path2D;
import java.awt.image.BufferedImage;
import java.io.File;

/** 90 sn bitince acilan Zaman / Doygunluk cizgi grafigi (10 renk). Otomatik grafik.png kaydeder. */
public class ChartFrame extends JFrame {
    private final ChartPanel chart;

    public ChartFrame(double[][] history, String title) {
        super(title);
        chart = new ChartPanel(history);
        add(chart, BorderLayout.CENTER);
        JButton save = new JButton("PNG olarak kaydet");
        save.addActionListener(e -> savePng());
        add(save, BorderLayout.SOUTH);
        setSize(1100, 650);
        setLocationRelativeTo(null);
        setVisible(true);
        SwingUtilities.invokeLater(this::savePng);   // rapor icin otomatik ekran goruntusu
    }

    private void savePng() {
        try {
            BufferedImage img = new BufferedImage(chart.getWidth(), chart.getHeight(), BufferedImage.TYPE_INT_RGB);
            Graphics2D g = img.createGraphics();
            chart.paint(g);
            g.dispose();
            ImageIO.write(img, "png", new File("grafik.png"));
        } catch (Exception ex) {
            ex.printStackTrace();
        }
    }

    private static class ChartPanel extends JPanel {
        private static final Color[] COLORS = {
            new Color(230, 25, 75), new Color(60, 180, 75), new Color(0, 130, 200),
            new Color(245, 130, 48), new Color(145, 30, 180), new Color(0, 160, 160),
            new Color(170, 110, 40), new Color(128, 128, 0), new Color(240, 50, 230),
            new Color(60, 60, 60)
        };
        private final double[][] history;

        ChartPanel(double[][] history) {
            this.history = history;
            setBackground(Color.WHITE);
        }

        @Override
        protected void paintComponent(Graphics g0) {
            super.paintComponent(g0);
            Graphics2D g = (Graphics2D) g0.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int w = getWidth(), h = getHeight();
            int left = 70, right = 130, top = 40, bottom = 55;
            int pw = w - left - right, ph = h - top - bottom;
            int dur = history[0].length - 1;

            g.setFont(g.getFont().deriveFont(Font.BOLD, 15f));
            g.drawString("Tavuklarin Zaman / Doygunluk Grafigi", left, 25);
            g.setFont(g.getFont().deriveFont(Font.PLAIN, 12f));

            // yatay izgara (-100 ... +100)
            for (int v = -100; v <= 100; v += 25) {
                int y = top + (int) ((100 - v) / 200.0 * ph);
                g.setColor(v == 0 ? Color.GRAY : new Color(225, 225, 225));
                g.drawLine(left, y, left + pw, y);
                g.setColor(Color.BLACK);
                g.drawString("%" + v, left - 45, y + 4);
            }
            // dikey izgara (0 ... 90 sn)
            for (int tsec = 0; tsec <= dur; tsec += 10) {
                int x = left + (int) ((double) tsec / dur * pw);
                g.setColor(new Color(225, 225, 225));
                g.drawLine(x, top, x, top + ph);
                g.setColor(Color.BLACK);
                g.drawString(tsec + "", x - 6, top + ph + 18);
            }
            g.drawString("Zaman (sn)", left + pw / 2 - 25, h - 12);
            g.drawRect(left, top, pw, ph);

            // cizgiler
            g.setStroke(new BasicStroke(2f));
            for (int i = 0; i < history.length; i++) {
                Path2D path = new Path2D.Double();
                for (int tsec = 0; tsec <= dur; tsec++) {
                    double x = left + (double) tsec / dur * pw;
                    double y = top + (100 - history[i][tsec]) / 200.0 * ph;
                    if (tsec == 0) path.moveTo(x, y); else path.lineTo(x, y);
                }
                g.setColor(COLORS[i % COLORS.length]);
                g.draw(path);
                // gosterge
                g.fillRect(left + pw + 15, top + 10 + i * 22, 14, 14);
                g.setColor(Color.BLACK);
                g.drawString("Tavuk " + i, left + pw + 35, top + 22 + i * 22);
            }
            g.dispose();
        }
    }
}
