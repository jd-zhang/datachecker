package com.klustron;

import net.sourceforge.argparse4j.inf.Namespace;

public class CommonCheckParam {
    private boolean checkdebug;
    private boolean stop_on_first;

    private int batch_count;
    private int batch_interval;
    private int cur = 0;

    private int table_diff_max;
    private int total_diff_max;
    private int curdiff = 0;

    public CommonCheckParam() {
        this.checkdebug = true;
        this.stop_on_first = true;
        this.batch_count = -1;
        this.batch_interval = 1000;
        this.table_diff_max = 10;
        this.total_diff_max = 100;
    }

    public CommonCheckParam(boolean checkdebug,
            boolean stop_on_first,
            int batch_count,
            int batch_interval,
            int table_diff_max,
            int total_diff_max) {
        super();
        this.checkdebug = checkdebug;
        this.stop_on_first = stop_on_first;
        this.batch_count = batch_count;
        this.batch_interval = batch_interval;
        this.table_diff_max = table_diff_max;
        this.total_diff_max = total_diff_max;
    }
    public boolean isCheckDebug() {
        return checkdebug;
    }
    public void setCheckDebug(boolean checkdebug) {
        this.checkdebug = checkdebug;
    }
    public boolean isStopOnFirst() {
        return stop_on_first;
    }
    public void setStopOnFirst(boolean stop_on_first) {
        this.stop_on_first = stop_on_first;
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
        boolean checkdebug = argmap.getBoolean("checkdebug");
        boolean stoponfirst = argmap.getBoolean("stop_on_first");
        int batch_cnt = argmap.getInt("batch_count");
        int batch_sleep = argmap.getInt("batch_interval");
        int table_diff = argmap.getInt("table_diff_max");
        int total_diff = argmap.getInt("total_diff_max");
        return new CommonCheckParam(checkdebug, stoponfirst,
            batch_cnt, batch_sleep, table_diff, total_diff);
    }

}
