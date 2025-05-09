package com.klustron.db;

public class ThreadUtil {

    public static void joinThread(Thread thr) {
        if (thr != null) {
            try {
                thr.join();
            } catch (Exception ex) {
                // No op.
            }
        }
    }

    public static void sleep(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException ex) {
            // No thing to do.
        }
    }
}
