package com.klustron;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.klustron.cdc.ReqObjectBase;

public class CDCHandler {

    public static String getCDCEndPoint(String ipport) {
        return String.format("http://%s/kunlun_cdc", ipport);
    }

    public static String cdcPrimaryReq() throws Exception {
        ObjectMapper mapper = new ObjectMapper();
        ReqObjectBase obj = new ReqObjectBase(
                  "1.0", "",  "get_leader",Utility.getTimestampString(),"test");
        return mapper.writeValueAsString(obj);
    }



    }
