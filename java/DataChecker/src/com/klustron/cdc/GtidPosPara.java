package com.klustron.cdc;

public class GtidPosPara extends CommonPara {
    private String gtids_pos;

    public GtidPosPara(String gtids_pos) {
        super();
        this.gtids_pos = gtids_pos;
    }

    public GtidPosPara(String meta_db,
            String cluster_name,
            String dump_tables,
            String gtids_pos) {
        super(meta_db, cluster_name, dump_tables);
        this.gtids_pos = gtids_pos;
    }

    public String getGtids_pos() {
        return gtids_pos;
    }

    public void setGtids_pos(String gtids_pos) {
        this.gtids_pos = gtids_pos;
    }

    @Override
    public String toString() {
        return "GtidPosPara [gtids_pos=" + gtids_pos + ", super="
                + super.toString() + "]";
    }
}
