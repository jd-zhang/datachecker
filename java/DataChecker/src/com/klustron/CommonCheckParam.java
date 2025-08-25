package com.klustron;

import static net.sourceforge.argparse4j.impl.Arguments.storeTrue;

import java.util.HashMap;
import java.util.Map;

import net.sourceforge.argparse4j.inf.ArgumentParser;
import net.sourceforge.argparse4j.inf.Namespace;

public class CommonCheckParam {
    private boolean cdcdebug;
    private boolean checkdebug;
    private boolean sqldebug;
    private boolean timedebug;
    private boolean onlytables;

    private int batch_count;
    private int batch_interval;
    private int cur = 0;

    private int table_diff_max;
    private long total_diff_max;
    private long curdiff = 0;

    private int doubleprecision;
    private int threadCount;

    private String table_filter;
    private String progressCfg;

    public CommonCheckParam() {
        this.onlytables = false;
        this.cdcdebug = false;
        this.checkdebug = true;
        this.sqldebug = false;
        this.timedebug = false;
        this.batch_count = -1;
        this.batch_interval = 1000;
        this.table_diff_max = 10;
        this.total_diff_max = 100;
        this.doubleprecision = 15;
        this.threadCount = 1;
        this.table_filter = "";
        this.progressCfg = "";
    }

    public CommonCheckParam(
            boolean onlytables,
            boolean cdcdebug,
            boolean checkdebug,
            boolean sqldebug,
            boolean timedebug,
            int batch_count,
            int batch_interval,
            int table_diff_max,
            long total_diff_max,
            int double_precision,
            int thread_cnt,
            String filter,
            String progress) {
        super();
        this.onlytables = onlytables;
        this.cdcdebug = cdcdebug;
        this.checkdebug = checkdebug;
        this.sqldebug = sqldebug;
        this.timedebug = timedebug;
        this.batch_count = batch_count;
        this.batch_interval = batch_interval;
        this.table_diff_max = table_diff_max;
        this.total_diff_max = total_diff_max;
        this.doubleprecision = double_precision;
        this.threadCount = thread_cnt;
        this.table_filter = filter;
        this.progressCfg = progress;
    }

    public boolean onlyTalbes() {
        return this.onlytables;
    }

    public void setOnlyTables(boolean v) {
        this.onlytables = v;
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

    public void setTimeDebug(boolean v) {
        this.timedebug = v;
    }

    public boolean isTimeDebug() {
        return this.timedebug;
    }

    public int getDoublePrecision() {
        return doubleprecision;
    }

    public void setDoublePrecision(int doubleprecision) {
        this.doubleprecision = doubleprecision;
    }

    public int getThreadCount() {
        return threadCount;
    }

    public void setThreadCount(int threadCount) {
        this.threadCount = threadCount;
    }

    public String getTableFilter() {
        return table_filter;
    }

    public void setTableFilter(String table_filter) {
        this.table_filter = table_filter;
    }

    public String getProgressConfig() {
        return progressCfg;
    }

    public void setProgressConfig(String progress_cfg) {
        this.progressCfg = progress_cfg;
    }

    public static Map<String, Integer> getProcessConfigMap(String str) {
        String cfg = str.trim();
        Map<String, Integer> pmap = new HashMap<>();
        String[] cfgs = cfg.split(",|#");
        for (String c: cfgs) {
           String item = c.trim();
           if (item.equals("")) {
               continue;
           }
           // System.out.println(item);
           String[] pairs = item.split(":");
           if (pairs == null ) {
               continue;
           }
           String tb = pairs[0].trim();
           Integer time = 20;
           if (pairs.length >= 2) {
               time = Integer.valueOf(pairs[1]);
           }
           pmap.put(tb, time);
        }
        return pmap;
    }

    public Map<String, Integer> getProcessConfigMap() {
        return getProcessConfigMap(this.progressCfg);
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

    public void addToTotalMax(long cnt) {
        curdiff += cnt;
    }


    public boolean shouldStop() {
        if (total_diff_max <= 0) {
            return false;
        }
        return curdiff >= total_diff_max;
    }

    public static CommonCheckParam fromNamespace(Namespace argmap) {
        boolean onlytables = argmap.getBoolean("onlytables");
        boolean cdcdebug = argmap.getBoolean("cdcdebug");
        boolean checkdebug = argmap.getBoolean("checkdebug");
        boolean sqldebug = argmap.getBoolean("sqldebug");
        boolean tmdebug = argmap.getBoolean("timedebug");
        int batch_cnt = argmap.getInt("batch_count");
        int batch_sleep = argmap.getInt("batch_interval");
        int table_diff = argmap.getInt("table_diff_max");
        long total_diff = argmap.getLong("total_diff_max");
        int double_precision = argmap.getInt("double_precision");
        int threads = argmap.getInt("threads");
        String filter = argmap.getString("table_filter");
        String progresscfg = argmap.getString("progress_cfg");
        return new CommonCheckParam(onlytables, cdcdebug, checkdebug, sqldebug, tmdebug,
            batch_cnt, batch_sleep, table_diff, total_diff, double_precision,
            threads, filter, progresscfg);
    }

    public static void setArgumentParser(ArgumentParser parser) {
        parser.addArgument("--onlytables").help("only compare table list in both databases.").action(storeTrue());
        parser.addArgument("--debug").help("whether to turn on all debug").action(storeTrue());
        parser.addArgument("--cdcdebug").help("whether to turn on cdc operation debug").action(storeTrue());
        parser.addArgument("--checkdebug").help("whether to turn on check operation debug").action(storeTrue());
        parser.addArgument("--sqldebug").help("whether to turn on check sql debug").action(storeTrue());
        parser.addArgument("--timedebug").help("whether to turn on check time debug").action(storeTrue());
        parser.addArgument("--batch_count").help("The records checked in a batch").type(Integer.class).setDefault(-1);
        parser.addArgument("--batch_interval").help("The interval between batches").type(Integer.class).setDefault(-1);
        parser.addArgument("--table_diff_max").help("Max different records shown for a table").type(Integer.class).setDefault(10);
        parser.addArgument("--total_diff_max").help("Max different records shown in total").type(Long.class).setDefault(100L);
        parser.addArgument("--table_filter").help("tables for check, use regular expression").setDefault(".*");
        parser.addArgument("--double_precision").help("The double precision").type(Integer.class).setDefault(13);
        parser.addArgument("--threads").help("max threads used for comparison").type(Integer.class).setDefault(4);
        parser.addArgument("--progress_cfg").help("the progress display configuration").setDefault("");
    }

    public static void main(String[] args) {
        Map<String, Integer> pmap = getProcessConfigMap(":2,meter_en:5,meter_tj:15#meter_ey:4,meter_eu:10,meter_en:7,meter_eq");
        System.out.println(pmap.toString());
    }
}
