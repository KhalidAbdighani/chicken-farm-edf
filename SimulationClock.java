/** Simülasyon saati: her saniye monitörü tick'ler, 90 sn sonra bitirir. */
public class SimulationClock extends Thread {
    private final FeederMonitor monitor;
    private final int duration;
    private final Runnable onFinish;

    public SimulationClock(FeederMonitor monitor, int duration, Runnable onFinish) {
        super("Saat");
        this.monitor = monitor;
        this.duration = duration;
        this.onFinish = onFinish;
        setDaemon(true);
    }

    @Override
    public void run() {
        try {
            long start = System.nanoTime();
            for (int i = 1; i <= duration; i++) {
                // kayma (drift) olmaması için mutlak zamana göre uyu
                long wait = (start + i * 1_000_000_000L - System.nanoTime()) / 1_000_000L;
                if (wait > 0) Thread.sleep(wait);
                monitor.tick();
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } finally {
            monitor.finish();
            onFinish.run();
        }
    }
}
