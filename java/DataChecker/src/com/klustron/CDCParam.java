package com.klustron;

import static net.sourceforge.argparse4j.impl.Arguments.storeTrue;

import net.sourceforge.argparse4j.inf.ArgumentParser;
import net.sourceforge.argparse4j.inf.Namespace;

public class CDCParam {
    private String cdcAddr;
    private String metaDbs;
    private String jobName;
    private String dumpTables;
    private boolean skipCdc;
    private String cdcTable;

    public CDCParam() {
        this.cdcAddr = "";
        this.metaDbs = "";
        this.jobName = "";
        this.dumpTables = "";
        this.skipCdc = true;
        this.cdcTable = "kunlun_cdc_dump_state";
    }

    public CDCParam(String cdcAddr,
            String metaDbs,
            String jobName,
            String dumpTables,
            boolean skipCdc,
            String cdcTable) {
        super();
        this.cdcAddr = cdcAddr;
        this.metaDbs = metaDbs;
        this.jobName = jobName;
        this.dumpTables = dumpTables;
        this.skipCdc = skipCdc;
        this.cdcTable = cdcTable;
    }

    public String getCdcAddr() {
        return cdcAddr;
    }

    public void setCdcAddr(String cdcAddr) {
        this.cdcAddr = cdcAddr;
    }

    public String getMetaDbs() {
        return metaDbs;
    }

    public void setMetaDbs(String metaDbs) {
        this.metaDbs = metaDbs;
    }

    public String getJobName() {
        return jobName;
    }

    public void setJobName(String jobName) {
        this.jobName = jobName;
    }

    public String getDumpTables() {
        return dumpTables;
    }

    public void setDumpTables(String dumpTables) {
        this.dumpTables = dumpTables;
    }

    public boolean isSkipCdc() {
        return skipCdc;
    }

    public void setSkipCdc(boolean skipCdc) {
        this.skipCdc = skipCdc;
    }

    public String getCdcTable() {
        return cdcTable;
    }

    public void setCdcTable(String cdcTable) {
        this.cdcTable = cdcTable;
    }

    public static void setArgumentParser(ArgumentParser parser,
                                         String cdcaddr,
                                         String metadbs,
                                         String jobname,
                                         String dumptables) {
        parser.addArgument("--cdc").help("cdc addresses").setDefault(cdcaddr);
        parser.addArgument("--metadbs").help("meta addresses")
              .setDefault(metadbs);
        parser.addArgument("--job_name").help("job name").setDefault(jobname);
        parser.addArgument("--dump_tables").help("tables to dump")
              .setDefault(dumptables);
        parser.addArgument("--skipcdc").help("whether to skip cdc")
        .action(storeTrue());
        parser.addArgument("--cdctable").help("the cdc dump state table name")
              .setDefault("kunlun_cdc_dump_state");
    }

    public static CDCParam fromNamespace(Namespace argmap) {
        return new CDCParam(
                   argmap.getString("cdc"),
                   argmap.getString("metadbs"),
                   argmap.getString("job_name"),
                   argmap.getString("dump_tables"),
                   argmap.getBoolean("skipcdc"),
                   argmap.getString("cdctable")
                );
    }

}
