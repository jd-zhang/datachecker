package com.klustron.cdc;

public class CommonReq extends ReqObjectBase {
    private CommonPara paras;

    public CommonReq() {
        super();
    }

    public CommonReq(String version,
            String job_id,
            String job_type,
            String timestamp,
            String user_name,
            CommonPara paras) {
        super(version, job_id, job_type, timestamp, user_name);
        this.paras = paras;
    }

    public CommonPara getParas() {
        return paras;
    }

    public void setParas(CommonPara paras) {
        this.paras = paras;
    }

    @Override
    public String toString() {
        return "CommonReq [paras=" + paras + ", super=" + super.toString()
                + "]";
    }
}
