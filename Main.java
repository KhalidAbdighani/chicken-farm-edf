import javax.swing.*;

/**
 * Calistirma:  java Main            -> orijinal veri seti
 *              java Main modified   -> Tavuk0 S=10, Tavuk2 S=11, Tavuk8 S=12
 */
public class Main {
    static final int DURATION = 90;   // saniye

    public static void main(String[] args) {
        boolean modified = args.length > 0 && args[0].equalsIgnoreCase("modified");

        // {C, T, S}
        int[][] data = {
            {15, 20, 25}, {4, 15, 6}, {12, 25, 22}, {5, 12, 7}, {15, 30, 28},
            {6, 18, 8}, {10, 22, 15}, {3, 10, 4}, {14, 28, 24}, {7, 19, 10}
        };
        if (modified) {
            data[0][2] = 10;
            data[2][2] = 11;
            data[8][2] = 12;
        }

        FeederMonitor monitor = new FeederMonitor();
        Chicken[] chickens = new Chicken[data.length];
        for (int i = 0; i < data.length; i++) {
            chickens[i] = new Chicken(i, data[i][0], data[i][1], data[i][2], monitor);
            monitor.addChicken(chickens[i]);
        }
        monitor.beginSimulation(DURATION);

        String title = "Tavuk Ciftligi - EDF" + (modified ? " (degistirilmis veri)" : "");
        SwingUtilities.invokeLater(() -> {
            new FarmFrame(monitor, data, DURATION, title).setVisible(true);
            for (Chicken c : chickens) c.start();
            new SimulationClock(monitor, DURATION, () ->
                SwingUtilities.invokeLater(() -> new ChartFrame(monitor.getHistory(), title))
            ).start();
        });
    }
}
