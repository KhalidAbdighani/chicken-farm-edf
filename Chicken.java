/**
 * Her tavuk bağımsız bir iş parçacığıdır (Thread).
 * Tavuk her saniye "tick" bekler, sonra monitöre kendi adımını bildirir.
 * Durum alanları yalnızca FeederMonitor'ün kilidi altında değiştirilir.
 */
public class Chicken extends Thread {
    final int id;
    final int c;   // Ci: tam doyma süresi
    final int t;   // Ti: tam tok kalma süresi
    final int s;   // Si: açlığa dayanma süresi (deadline)

    // ---- Monitör kilidi altında yönetilen durum ----
    ChickenState state = ChickenState.HUNGRY;
    int deadline;          // mutlak ölüm zamanı (sn)
    double fullRemaining;  // kalan tokluk süresi
    int eaten;             // yemlikte geçirilen süre

    private final FeederMonitor monitor;

    public Chicken(int id, int c, int t, int s, FeederMonitor monitor) {
        super("Tavuk-" + id);
        this.id = id;
        this.c = c;
        this.t = t;
        this.s = s;
        this.monitor = monitor;
        setDaemon(true);
    }

    @Override
    public void run() {
        int seen = 0;
        try {
            while (true) {
                seen = monitor.awaitNextTick(seen);   // bir sonraki saniyeyi bekle
                if (seen < 0) break;                  // simülasyon bitti
                if (monitor.chickenStep(this)) break; // true = tavuk öldü, thread biter
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    /** Grafik için doygunluk yüzdesi: -100 (ölüm) ... +100 (tam tok). */
    double saturationPercent(int now) {
        switch (state) {
            case FULL:
                return 100.0 * fullRemaining / t;
            case HUNGRY:
                return -100.0 * hungerFraction(now);
            case EATING: {
                double p = (double) eaten / c;
                return 100.0 * p - 100.0 * (1 - p) * hungerFraction(now);
            }
            default:
                return -100.0;
        }
    }

    private double hungerFraction(int now) {
        double f = (now - (deadline - s)) / (double) s;
        return Math.max(0, Math.min(1, f));
    }
}
