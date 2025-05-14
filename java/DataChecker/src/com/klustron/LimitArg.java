package com.klustron;

public class LimitArg {
    private long limit;
    private long current;
    private boolean enough = false;
    private boolean debug = false;

    public LimitArg(long l, long c, boolean debug) {
        this.limit = l;
        this.current = c;
        this.debug = debug;
    }

    public LimitArg(long l, boolean debug) {
        this(l, 0, debug);
    }

    public LimitArg(long l) {
        this(l, 0, false);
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

    public boolean isDebug() {
        return debug;
    }

    public void setDebug(boolean debug) {
        this.debug = debug;
    }

    @Override
    public String toString() {
        return String.format("{limit=%d, current=%d, enough=%b, debug=%b}",
                             limit, current, enough, debug);
    }

}
