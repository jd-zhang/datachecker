package com.klustron.cdc;

public class RespObjectBase {

    public static class Attachment {
        private String serverId;
        private String ipPort;

        public Attachment() {
            super();
        }

        public Attachment(String serverId, String ipPort) {
            super();
            this.serverId = serverId;
            this.ipPort = ipPort;
        }

        public String getServerId() {
            return serverId;
        }

        public void setServerId(String serverId) {
            this.serverId = serverId;
        }

        public String getIpPort() {
            return ipPort;
        }

        public void setIpPort(String ipPort) {
            this.ipPort = ipPort;
        }

        @Override
        public String toString() {
            return "Attachment [serverId=" + serverId + ", ipPort=" + ipPort
                    + "]";
        }
    }

    private String version;
    private String error_code;
    private String error_info;
    private String status;
    private Attachment attachment;

    public RespObjectBase() {
        super();
    }

    public RespObjectBase(String version,
            String error_code,
            String error_info,
            String status,
            Attachment attachment) {
        super();
        this.version = version;
        this.error_code = error_code;
        this.error_info = error_info;
        this.status = status;
        this.attachment = attachment;
    }

    public String getVersion() {
        return version;
    }

    public void setVersion(String version) {
        this.version = version;
    }

    public String getError_code() {
        return error_code;
    }

    public void setError_code(String error_code) {
        this.error_code = error_code;
    }

    public String getError_info() {
        return error_info;
    }

    public void setError_info(String error_info) {
        this.error_info = error_info;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public Attachment getAttachment() {
        return attachment;
    }

    public void setAttachment(Attachment attachment) {
        this.attachment = attachment;
    }

    @Override
    public String toString() {
        return "RespObjectBase [version=" + version + ", error_code="
                + error_code + ", error_info=" + error_info + ", status="
                + status + ", attachment=" + attachment + "]";
    }

}
