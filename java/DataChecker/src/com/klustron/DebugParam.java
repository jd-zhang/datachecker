package com.klustron;

public class DebugParam {
    private boolean checkDebug;
    private boolean stopOnFirst;

    public DebugParam(boolean checkdebug, boolean stoponfirst) {
        super();
        this.checkDebug = checkdebug;
        this.stopOnFirst = stoponfirst;
    }

    public boolean isCheckDebug() {
        return checkDebug;
    }

    public void setCheckDebug(boolean checkDebug) {
        this.checkDebug = checkDebug;
    }

    public boolean isStopOnFirst() {
        return stopOnFirst;
    }

    public void setStopOnFirst(boolean stopOnFirst) {
        this.stopOnFirst = stopOnFirst;
    }

}
