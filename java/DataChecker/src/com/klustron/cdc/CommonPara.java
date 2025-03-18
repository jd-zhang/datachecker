package com.klustron.cdc;

public class CommonPara {
    private String meta_db;
    private String cluster_name;
    private String dump_tables;

    public CommonPara() {
        super();
    }

    public CommonPara(String meta_db,
            String cluster_name,
            String dump_tables) {
        super();
        this.meta_db = meta_db;
        this.cluster_name = cluster_name;
        this.dump_tables = dump_tables;
    }

    public String getMeta_db() {
        return meta_db;
    }

    public void setMeta_db(String meta_db) {
        this.meta_db = meta_db;
    }

    public String getCluster_name() {
        return cluster_name;
    }

    public void setCluster_name(String cluster_name) {
        this.cluster_name = cluster_name;
    }

    public String getDump_tables() {
        return dump_tables;
    }

    public void setDump_tables(String dump_tables) {
        this.dump_tables = dump_tables;
    }

    @Override
    public String toString() {
        return "CommonPara [meta_db=" + meta_db + ", cluster_name="
                + cluster_name + ", dump_tables=" + dump_tables + "]";
    }

}
