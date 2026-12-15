import javax.swing.*;
import java.awt.*;
import java.util.List;

/** Gercek zamanli izleme penceresi: 10 tavuk paneli (2x5). */
public class FarmFrame extends JFrame {
    private final FeederMonitor monitor;
    private final int duration;
    private final ChickenPanel[] panels;
    private final JLabel status = new JLabel("", SwingConstants.CENTER);

    public FarmFrame(FeederMonitor monitor, int[][] data, int duration, String title) {
        super(title);
        this.monitor = monitor;
        this.duration = duration;
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setLayout(new BorderLayout(6, 6));

        status.setFont(status.getFont().deriveFont(Font.BOLD, 16f));
        add(status, BorderLayout.NORTH);

        JPanel grid = new JPanel(new GridLayout(2, 5, 6, 6));
        panels = new ChickenPanel[data.length];
        for (int i = 0; i < data.length; i++) {
            panels[i] = new ChickenPanel(i, data[i][0], data[i][1], data[i][2]);
            grid.add(panels[i]);
        }
        add(grid, BorderLayout.CENTER);

        setSize(1300, 520);
        setLocationRelativeTo(null);

        // Arayuzu 100 ms'de bir monitorden okuyarak guncelle
        new Timer(100, e -> refresh()).start();
        refresh();
    }

    private void refresh() {
        FeederMonitor.Snapshot snap = monitor.snapshot();
        List<FeederMonitor.ChickenView> views = snap.chickens();
        for (FeederMonitor.ChickenView v : views) panels[v.id()].update(v);
        status.setText("Sure: " + snap.now() + " / " + duration + " sn   |   Yemlik: "
                + snap.eatingCount() + " / " + FeederMonitor.CAPACITY
                + "   |   Bekleyen: " + snap.waitingCount() + "   |   Olu: " + snap.deadCount());
    }
}
