import java.util.*;
import java.util.concurrent.locks.Condition;
import java.util.concurrent.locks.ReentrantLock;

/**
 * Yemlik = Monitor + EDF Zamanlayici.
 *  - ReentrantLock : paylasilan durumu (kuyruk, yemlik, sureler) korur.
 *  - tickCond      : tavuk thread'lerini her saniye uyandirir.
 *  - doneCond      : tum tavuklar adimini bitirince saat thread'ini uyandirir.
 * Zamanlama sirasi her saniye: tavuk adimlari -> schedule() (EDF + preemption) -> kayit.
 */
public class FeederMonitor {
    public static final int CAPACITY = 3;
    /** true: tavuk yemlikte yerken de deadline gecerse olur (C suresini deadline'a yetistirmeli). */
    public static final boolean DEADLINE_APPLIES_WHILE_EATING = true;

    /** GUI icin tavugun anlik goruntusu. */
    public record ChickenView(int id, ChickenState state, int eatPct, int fullPct,
                              int deathPct, int deathLeft, int c, int t, int s) {}

    public record Snapshot(int now, int eatingCount, int waitingCount, int deadCount,
                           List<ChickenView> chickens) {}

    private final ReentrantLock lock = new ReentrantLock(true);
    private final Condition tickCond = lock.newCondition();
    private final Condition doneCond = lock.newCondition();

    private final List<Chicken> chickens = new ArrayList<>();
    private final List<Chicken> eating = new ArrayList<>();
    /** Bekleme kuyrugu: deadline'i en yakin olan en onde (EDF). */
    private final PriorityQueue<Chicken> waiting = new PriorityQueue<>(
            Comparator.<Chicken>comparingInt(ch -> ch.deadline).thenComparingInt(ch -> ch.id));

    private int now = 0;
    private int expected = 0;
    private int reports = 0;
    private boolean finished = false;
    private double[][] history;   // [tavuk][saniye] -> doygunluk %

    /** Tavugu sisteme kaydeder; simulasyon basinda tavuklar ACIKTI durumundadir. */
    public void addChicken(Chicken ch) {
        lock.lock();
        try {
            ch.state = ChickenState.HUNGRY;
            ch.deadline = ch.s;
            chickens.add(ch);
            waiting.add(ch);
        } finally {
            lock.unlock();
        }
    }

    /** t=0 aninda ilk zamanlamayi yapar ve kaydi baslatir. */
    public void beginSimulation(int duration) {
        lock.lock();
        try {
            history = new double[chickens.size()][duration + 1];
            schedule();
            record();
        } finally {
            lock.unlock();
        }
    }

    /** Saat thread'i her saniye cagirir: tum tavuklarin adimini bekler, sonra zamanlar. */
    public void tick() throws InterruptedException {
        lock.lock();
        try {
            now++;
            expected = 0;
            for (Chicken ch : chickens) if (ch.state != ChickenState.DEAD) expected++;
            reports = 0;
            tickCond.signalAll();
            while (reports < expected) doneCond.await();
            schedule();
            record();
        } finally {
            lock.unlock();
        }
    }

    /** Tavuk thread'i yeni saniyeyi bekler. -1 donerse simulasyon bitmistir. */
    public int awaitNextTick(int seen) throws InterruptedException {
        lock.lock();
        try {
            while (now <= seen && !finished) tickCond.await();
            return finished ? -1 : now;
        } finally {
            lock.unlock();
        }
    }

    /** Tavugun 1 saniyelik adimi. Tavuk olduyse true doner. */
    public boolean chickenStep(Chicken ch) {
        lock.lock();
        try {
            switch (ch.state) {
                case FULL:
                    ch.fullRemaining -= 1;
                    if (ch.fullRemaining <= 0) makeHungry(ch);
                    break;
                case EATING:
                    ch.eaten++;
                    if (ch.eaten >= ch.c) finishEating(ch);
                    break;
                default:
                    break;
            }
            boolean exposed = ch.state == ChickenState.HUNGRY
                    || (DEADLINE_APPLIES_WHILE_EATING && ch.state == ChickenState.EATING);
            boolean dead = false;
            if (exposed && now >= ch.deadline) {   // Deadline Miss
                die(ch);
                dead = true;
            }
            reports++;
            if (reports >= expected) doneCond.signal();
            return dead;
        } finally {
            lock.unlock();
        }
    }

    // ---------------- Durum gecisleri (kilit altinda cagrilir) ----------------

    private void makeHungry(Chicken ch) {
        ch.state = ChickenState.HUNGRY;
        ch.fullRemaining = 0;
        ch.deadline = now + ch.s;   // mutlak deadline
        waiting.add(ch);            // yemlik talebi
        log("Tavuk " + ch.id + " ACIKTI (deadline=" + ch.deadline + ")");
    }

    private void finishEating(Chicken ch) {
        eating.remove(ch);
        ch.state = ChickenState.FULL;
        ch.fullRemaining = ch.t;    // tam doydu -> tam T kadar tok kalir
        ch.eaten = 0;
        log("Tavuk " + ch.id + " tam doydu");
    }

    private void die(Chicken ch) {
        waiting.remove(ch);
        eating.remove(ch);
        ch.state = ChickenState.DEAD;
        log("Tavuk " + ch.id + " OLDU");
    }

    private void admit(Chicken ch) {
        ch.state = ChickenState.EATING;
        ch.eaten = 0;
        eating.add(ch);
        log("Tavuk " + ch.id + " yemlige GIRDI (deadline=" + ch.deadline + ")");
    }

    /** Kovulma: yenen oranina gore kismi tokluk Tyeni = T * (eaten / C). */
    private void preempt(Chicken victim) {
        eating.remove(victim);
        victim.state = ChickenState.FULL;
        victim.fullRemaining = victim.t * (double) victim.eaten / victim.c;
        log("Tavuk " + victim.id + " KOVULDU (yedi=" + victim.eaten + "/" + victim.c
                + ", yeni tokluk=" + String.format("%.1f", victim.fullRemaining) + " sn)");
        victim.eaten = 0;
    }

    /** EDF + Preemption: her saniye sonunda yemlik doldurulur. */
    private void schedule() {
        while (!waiting.isEmpty()) {
            Chicken next = waiting.peek();                 // deadline'i en yakin bekleyen
            if (eating.size() < CAPACITY) {                // bos yer var
                waiting.poll();
                admit(next);
                continue;
            }
            // Yemlik dolu: icerideki en rahat (deadline'i en uzak) tavugu bul.
            // Bu saniye iceri girenler (eaten == 0) kovulmaz -> sonsuz dongu/ping-pong olmaz.
            Chicken victim = null;
            for (Chicken e : eating) {
                if (e.eaten <= 0) continue;
                if (victim == null || e.deadline > victim.deadline
                        || (e.deadline == victim.deadline && e.id > victim.id)) victim = e;
            }
            if (victim != null && next.deadline < victim.deadline) {
                preempt(victim);                           // kov
                waiting.poll();
                admit(next);                               // acil olani al
            } else {
                break;
            }
        }
    }

    private void log(String msg) {
        System.out.printf("[%02d sn] %s%n", now, msg);
    }

    private void record() {
        if (history == null || now >= history[0].length) return;
        for (Chicken ch : chickens) history[ch.id][now] = ch.saturationPercent(now);
    }

    /** Saat thread'i 90 sn sonunda cagirir; bekleyen tavuklari serbest birakir. */
    public void finish() {
        lock.lock();
        try {
            finished = true;
            tickCond.signalAll();
        } finally {
            lock.unlock();
        }
    }

    public Snapshot snapshot() {
        lock.lock();
        try {
            List<ChickenView> list = new ArrayList<>();
            int dead = 0;
            for (Chicken ch : chickens) {
                int eat = ch.state == ChickenState.EATING ? (int) Math.round(100.0 * ch.eaten / ch.c) : 0;
                int full = ch.state == ChickenState.FULL ? (int) Math.round(100.0 * ch.fullRemaining / ch.t) : 0;
                int death = 0, left = 0;
                if (ch.state == ChickenState.HUNGRY || ch.state == ChickenState.EATING) {
                    left = Math.max(0, ch.deadline - now);
                    death = (int) Math.round(100.0 * left / ch.s);
                }
                if (ch.state == ChickenState.DEAD) dead++;
                list.add(new ChickenView(ch.id, ch.state, eat, full, death, left, ch.c, ch.t, ch.s));
            }
            return new Snapshot(now, eating.size(), waiting.size(), dead, list);
        } finally {
            lock.unlock();
        }
    }

    public double[][] getHistory() {
        lock.lock();
        try {
            double[][] copy = new double[history.length][];
            for (int i = 0; i < history.length; i++) copy[i] = history[i].clone();
            return copy;
        } finally {
            lock.unlock();
        }
    }
}
