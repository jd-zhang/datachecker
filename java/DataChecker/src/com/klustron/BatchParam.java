package com.klustron;

public class BatchParam {
    private long count;
    private int interval;
    private long cur = 0;
    private boolean debug = false;

    public BatchParam(long cnt, int intv, boolean dbg) {
        this.count = cnt;
        this.interval = intv;
        this.debug = dbg;
    }

    public void incrCount() {
        if (interval <= 0 || count <= 0) {
            return;
        }
        cur++;
        if (cur >= count) {
            cur = 0;
        }
    }

    public void handleSleep() {
        if (interval <= 0 || count <= 0) {
            return;
        }
        if (cur == 0) {
            try {
                if (debug) {
                    System.out.printf("sleeping %d seconds\n", debug);
                }
                Thread.sleep(interval * 1000);
            } catch (InterruptedException ex) {
                // No op currently.
            }
        }
    }
}
