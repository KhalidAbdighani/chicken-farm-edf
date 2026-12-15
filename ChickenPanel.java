import javax.swing.*;
import java.awt.*;

/** Tek bir tavuk icin panel: durum yazisi/rengi + 3 ilerleme cubugu. */
public class ChickenPanel extends JPanel {
    private final JLabel title = new JLabel("", SwingConstants.CENTER);
    private final JLabel stateLabel = new JLabel("", SwingConstants.CENTER);
    private final JProgressBar eatBar = makeBar(new Color(46, 160, 67));
    private final JProgressBar fullBar = makeBar(new Color(52, 120, 220));
    private final JProgressBar deathBar = makeBar(new Color(200, 50, 50));

    public ChickenPanel(int id, int c, int t, int s) {
        setLayout(new GridLayout(5, 1, 4, 4));
        setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Color.DARK_GRAY),
                BorderFactory.createEmptyBorder(6, 6, 6, 6)));
        title.setText("Tavuk " + id + "  (C=" + c + ", T=" + t + ", S=" + s + ")");
        title.setFont(title.getFont().deriveFont(Font.BOLD, 12f));
        stateLabel.setFont(stateLabel.getFont().deriveFont(Font.BOLD, 16f));
        stateLabel.setOpaque(true);
        add(title);
        add(stateLabel);
        add(eatBar);
        add(fullBar);
        add(deathBar);
    }

    private static JProgressBar makeBar(Color color) {
        JProgressBar b = new JProgressBar(0, 100);
        b.setStringPainted(true);
        b.setForeground(color);
        return b;
    }

    public void update(FeederMonitor.ChickenView v) {
        setBackground(v.state().color);
        stateLabel.setBackground(v.state().color);
        stateLabel.setText(v.state().label);
        eatBar.setValue(v.eatPct());
        eatBar.setString("Yeme: %" + v.eatPct());
        fullBar.setValue(v.fullPct());
        fullBar.setString("Kalan tokluk: %" + v.fullPct());
        deathBar.setValue(v.deathPct());
        deathBar.setString("Olum esigi: " + v.deathLeft() + " sn");
    }
}
