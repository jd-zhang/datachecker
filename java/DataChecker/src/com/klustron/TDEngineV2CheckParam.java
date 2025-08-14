package com.klustron;

import net.sourceforge.argparse4j.inf.ArgumentParser;
import net.sourceforge.argparse4j.inf.Namespace;

public class TDEngineV2CheckParam extends CommonCheckParam {

    private String start_time;
    private String end_time;
    private int table_dup_max;

    public TDEngineV2CheckParam() {
        super();
        this.start_time = "1970-01-01 00:00:00";
        this.end_time = "2099-12-31 23:59:59";
        this.table_dup_max = 1;
    }

    public TDEngineV2CheckParam(boolean onlytables,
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
                                String processcfg,
                                String start_time,
                                String end_time,
                                int dup_max) {
        super(onlytables, cdcdebug, checkdebug, sqldebug, timedebug, batch_count,
              batch_interval, table_diff_max, total_diff_max,
              double_precision, thread_cnt, filter, processcfg);
        this.start_time = start_time;
        this.end_time = end_time;
        this.table_dup_max = dup_max;
    }

    public String getStartTime() {
        return start_time;
    }

    public void setStartTime(String stt) {
        this.start_time = stt;
    }

    public String getEndTime() {
        return end_time;
    }

    public void setEndTime(String ett) {
        this.end_time = ett;
    }

    public int getTableDupMax() {
        return this.table_dup_max;
    }

    public void setTableDupMax(int dupmax) {
        this.table_dup_max = dupmax;
    }

    public static TDEngineV2CheckParam fromNamespace(Namespace argmap) {
        boolean onlytables = argmap.getBoolean("onlytables");
        boolean cdcdebug = argmap.getBoolean("cdcdebug");
        boolean checkdebug = argmap.getBoolean("checkdebug");
        boolean sqldebug = argmap.getBoolean("sqldebug");
        boolean timedebug = argmap.getBoolean("timedebug");
        int batch_cnt = argmap.getInt("batch_count");
        int batch_sleep = argmap.getInt("batch_interval");
        int table_diff = argmap.getInt("table_diff_max");
        long total_diff = argmap.getLong("total_diff_max");
        String stt = argmap.getString("start_time");
        String ett = argmap.getString("end_time");
        int dup_max = argmap.getInt("table_dup_max");
        int double_precision = argmap.getInt("double_precision");
        int threads = argmap.getInt("threads");
        String filter = argmap.getString("table_filter");
        String processcfg = argmap.getString("progress_cfg");
        return new TDEngineV2CheckParam(onlytables, cdcdebug, checkdebug, sqldebug, timedebug,
                                        batch_cnt, batch_sleep,
                                        table_diff, total_diff, double_precision,
                                        threads, filter, processcfg,
                                        stt, ett, dup_max);
    }

    public static void setArgumentParser(ArgumentParser parser) {
        CommonCheckParam.setArgumentParser(parser);
        parser.addArgument("--start_time").help("start time(inclusive)").setDefault("NULL");
        parser.addArgument("--end_time").help("end time(inclusive)").setDefault("NULL");
        parser.addArgument("--table_dup_max").help("Max duplicate records shown for a table").type(Integer.class).setDefault(1);
    }
}
