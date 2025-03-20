package com.klustron;

public class BatchParam {
    private long count;
    private int interval;
    private long cur = 0;

    public BatchParam(long cnt, int intv) {
        this.count = cnt;
        this.interval = intv;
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
                Thread.sleep(interval * 1000);
            } catch (InterruptedException ex) {
                // No op currently.
            }
        }
    }
}
