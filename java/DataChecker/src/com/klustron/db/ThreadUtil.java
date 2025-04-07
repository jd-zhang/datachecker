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
}
