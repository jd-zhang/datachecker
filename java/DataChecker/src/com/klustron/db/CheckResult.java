package com.klustron.db;

public class CheckResult {
    boolean same;
    String info;

    public CheckResult() {
        this.same = true;
        this.info = "";
    }

    public CheckResult(boolean same, String info) {
        super();
        this.same = same;
        this.info = info;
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
}
