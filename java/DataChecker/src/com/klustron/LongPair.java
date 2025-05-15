package com.klustron;

public class LongPair {
    private long first = 0;
    private long second = 0;

    public LongPair() {
        first = 0;
        second = 0;
    }

    public LongPair(long f, long s) {
        first = f;
        second = s;
    }

    public long getFirst() {
        return this.first;
    }

    public long getSecond() {
        return this.second;
    }

    public synchronized void incrFirstSync(long v) {
        this.first +=  v;
    }

    public synchronized void incrSecondSync(long v) {
        this.second += v;
    }
}
