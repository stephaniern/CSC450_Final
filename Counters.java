// pm1.java

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

public class Counters {

    private static final Object ioLock = new Object();

    private static void safePrint(String msg) {
        synchronized (ioLock) {
            System.out.println(msg);
        }
    }

    static class UpCounter implements Runnable {
        private final String label;
        private final CountDownLatch done;
        private final boolean quiet;

        UpCounter(String label, CountDownLatch done, boolean quiet) {
            this.label = label;
            this.done = done;
            this.quiet = quiet;
        }

        @Override
        public void run() {
            for (int i = 0; i <= 20; i++) {
                if (!quiet) {
                    safePrint(label + " " + i);
                    try { TimeUnit.MILLISECONDS.sleep(50); } catch (InterruptedException ignored) {}
                }
            }
            done.countDown();
        }
    }

    static class DownCounter implements Runnable {
        private final String label;
        private final CountDownLatch startSignal;
        private final boolean quiet;

        DownCounter(String label, CountDownLatch startSignal, boolean quiet) {
            this.label = label;
            this.startSignal = startSignal;
            this.quiet = quiet;
        }

        @Override
        public void run() {
            try {
                startSignal.await();
            } catch (InterruptedException ignored) {}

            for (int i = 20; i >= 0; i--) {
                if (!quiet) {
                    safePrint(label + " " + i);
                    try { TimeUnit.MILLISECONDS.sleep(50); } catch (InterruptedException ignored) {}
                }
            }
        }
    }

    public static void main(String[] args) throws Exception {
        String prefix = (args.length >= 1) ? args[0] : null;
        boolean quiet = (args.length >= 2) && "quiet".equalsIgnoreCase(args[1]);

        String upLabel = (prefix == null ? "Up:" : prefix + " Up:");
        String downLabel = (prefix == null ? "Down:" : prefix + " Down:");

        safePrint("Starting counters...");
        CountDownLatch upDone = new CountDownLatch(1);

        Thread t1 = new Thread(new UpCounter(upLabel, upDone, quiet), "UpCounter");
        Thread t2 = new Thread(new DownCounter(downLabel, upDone, quiet), "DownCounter");

        long startNs = System.nanoTime();
        t1.start();
        t2.start();
        t1.join();
        t2.join();
        long endNs = System.nanoTime();

        safePrint("All done. Elapsed (approx): " + (endNs - startNs) / 1_000_000 + " ms" +
                  (quiet ? " [quiet mode]" : ""));
    }
}
