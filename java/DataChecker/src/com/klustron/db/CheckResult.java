package com.klustron.db;

public class CheckResult {
    boolean same;
    String info;
    private long num;

    public CheckResult() {
        this.same = true;
        this.info = "";
    }

    public CheckResult(boolean same, String info, long num) {
        super();
        this.same = same;
        this.info = info;
        this.num = num;
    }

    public CheckResult(boolean same, String info) {
        this(same, info, 0);
    }

    public boolean isSame() {
        return same;
    }

    public void setSame(boolean same) {
        this.same = same;
    }

    public String getInfo() {
        return info;
    }

    public void setInfo(String info) {
        this.info = info;
    }

    public void setNum(long n) {
        this.num = n;
    }

    public long getNum() {
        return this.num;
    }
}
