package com.klustron;

import net.sourceforge.argparse4j.inf.Namespace;

public class CommonCheckParam {
    private boolean cdcdebug;
    private boolean checkdebug;
    private boolean sqldebug;
    private boolean stop_on_first;

    private int batch_count;
    private int batch_interval;
    private int cur = 0;

    private int table_diff_max;
    private int total_diff_max;
    private int curdiff = 0;

    private int doubleprecision;

    public CommonCheckParam() {
        this.cdcdebug = false;
        this.checkdebug = true;
        this.sqldebug = false;
        this.stop_on_first = true;
        this.batch_count = -1;
        this.batch_interval = 1000;
        this.table_diff_max = 10;
        this.total_diff_max = 100;
        this.doubleprecision = 15;
    }

    public CommonCheckParam(
            boolean cdcdebug,
            boolean checkdebug,
            boolean sqldebug,
            boolean stop_on_first,
            int batch_count,
            int batch_interval,
            int table_diff_max,
            int total_diff_max,
            int double_precision) {
        super();
        this.cdcdebug = cdcdebug;
        this.checkdebug = checkdebug;
        this.sqldebug = sqldebug;
        this.stop_on_first = stop_on_first;
        this.batch_count = batch_count;
        this.batch_interval = batch_interval;
        this.table_diff_max = table_diff_max;
        this.total_diff_max = total_diff_max;
        this.doubleprecision = double_precision;
    }

    public boolean isCdcDebug() {
        return this.cdcdebug;
    }

    public void setCdcDebug(boolean v) {
        this.cdcdebug = v;
    }

    public boolean isCheckDebug() {
        return checkdebug;
    }
    public void setCheckDebug(boolean checkdebug) {
        this.checkdebug = checkdebug;
    }

    public boolean isSqlDebug() {
        return this.sqldebug;
    }

    public void setSqlDebug(boolean v) {
        this.sqldebug = v;
    }

    public boolean isStopOnFirst() {
        return stop_on_first;
    }
    public void setStopOnFirst(boolean stop_on_first) {
        this.stop_on_first = stop_on_first;
    }

    public int getDoubleprecision() {
        return doubleprecision;
    }

    public void setDoubleprecision(int doubleprecision) {
        this.doubleprecision = doubleprecision;
    }

    public void incrCount() {
        if (batch_interval <= 0 || batch_count <= 0) {
            return;
        }
        cur++;
        if (cur >= batch_count) {
            cur = 0;
        }
    }

    public void handleSleep() {
        if (batch_interval <= 0 || batch_count <= 0) {
            return;
        }
        if (cur == 0) {
            try {
                if (checkdebug) {
                    System.out.printf("sleeping %d seconds\n", checkdebug);
                }
                Thread.sleep(batch_interval * 1000);
            } catch (InterruptedException ex) {
                // No op currently.
            }
        }
    }

    public int getTableMax() {
        return this.table_diff_max;
    }

    public long getTotalMax() {
        return this.total_diff_max;
    }

    public void addToTotalMax(int cnt) {
        curdiff += cnt;
    }


    public boolean shouldStop() {
        if (total_diff_max <= 0) {
            return false;
        }
        return curdiff >= total_diff_max;
    }



    public static CommonCheckParam fromNameSpace(Namespace argmap) {
        boolean cdcdebug = argmap.getBoolean("cdcdebug");
        boolean checkdebug = argmap.getBoolean("checkdebug");
        boolean sqldebug = argmap.getBoolean("sqldebug");
        boolean stoponfirst = argmap.getBoolean("stop_on_first");
        int batch_cnt = argmap.getInt("batch_count");
        int batch_sleep = argmap.getInt("batch_interval");
        int table_diff = argmap.getInt("table_diff_max");
        int total_diff = argmap.getInt("total_diff_max");
        int double_precision = argmap.getInt("double_precision");
        return new CommonCheckParam(cdcdebug, checkdebug, sqldebug, stoponfirst,
            batch_cnt, batch_sleep, table_diff, total_diff, double_precision);
    }
}
