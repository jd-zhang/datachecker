package com.klustron;

public class LimitArg {
    private long limit;
    private long current;
    private boolean enough = false;

    public LimitArg(long l, long c) {
        this.limit = l;
        this.current = c;
    }

    public LimitArg(long l) {
        this(l, 0);
    }

    public long getLimit() {
        return limit;
    }

    public void setLimit(long l) {
        this.limit = l;
    }

    public long getCurrent() {
        return current;
    }

    public void setCurrent(long c) {
        this.current = c;
    }

    public void incrCurrent() {
        this.current++;
    }

    public void incrCurrent(long inc) {
        this.current += inc;
    }

    public synchronized void incrCurrentSync() {
        this.current++;
    }

    public synchronized void incrCurrentSync(long inc) {
        this.current += inc;
    }

    public void setEnough(boolean e) {
        this.enough = e;
    }

    public boolean isEnough() {
        return (enough || (this.current >= this.limit));
    }
}
