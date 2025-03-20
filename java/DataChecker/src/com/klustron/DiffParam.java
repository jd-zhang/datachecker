package com.klustron;

public class DiffParam {

    private int table_max;
    private long total_max;
    private long curdiff = 0;

    public DiffParam(int tbmax, long ttmax) {
        this.table_max = tbmax;
        this.total_max = ttmax;
    }

    public int getTableMax() {
        return this.table_max;
    }

    public long getTotalMax() {
        return this.total_max;
    }

    public void addToTotalMax(int cnt) {
        curdiff += cnt;
    }

    public boolean shouldStop() {
        if (total_max <= 0) {
            return false;
        }
        return curdiff >= total_max;
    }

}
