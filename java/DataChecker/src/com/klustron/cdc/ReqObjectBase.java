package com.klustron.cdc;

public class ReqObjectBase {

    private String version;
    private String job_id;
    private String job_type;
    private String timestamp;
    private String user_name;

    public ReqObjectBase() {
        super();
    }

    public ReqObjectBase(String version,
            String job_id,
            String job_type,
            String timestamp,
            String user_name) {
        super();
        this.version = version;
        this.job_id = job_id;
        this.job_type = job_type;
        this.timestamp = timestamp;
        this.user_name = user_name;
    }

    public String getVersion() {
        return version;
    }

    public void setVersion(String version) {
        this.version = version;
    }

    public String getJob_id() {
        return job_id;
    }

    public void setJob_id(String job_id) {
        this.job_id = job_id;
    }

    public String getJob_type() {
        return job_type;
    }

    public void setJob_type(String job_type) {
        this.job_type = job_type;
    }

    public String getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(String timestamp) {
        this.timestamp = timestamp;
    }

    public String getUser_name() {
        return user_name;
    }

    public void setUser_name(String user_name) {
        this.user_name = user_name;
    }

    @Override
    public String toString() {
        return "ReqObjectBase [version=" + version + ", job_id=" + job_id
                + ", job_type=" + job_type + ", timestamp=" + timestamp
                + ", user_name=" + user_name + "]";
    }

}