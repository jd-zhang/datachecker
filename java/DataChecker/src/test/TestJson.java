package test;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.klustron.Utility;
import com.klustron.cdc.ReqObjectBase;


public class TestJson {

    public static void test1() throws Exception {
        ObjectMapper om = new ObjectMapper();
        ReqObjectBase req = new ReqObjectBase(
        "1.0","", "get_leader", Utility.getTimestampString(), "test");
        String str = om.writeValueAsString(req);
        System.out.println(str);
        ReqObjectBase obj = om.readValue(str, ReqObjectBase.class);
        System.out.println(obj.toString());
    }

    public static void main(String[] args) throws Exception {
        // TODO Auto-generated method stub
        test1();
    }

}
