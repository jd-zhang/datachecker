package test;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.Charset;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.klustron.CDCHandler;
import com.klustron.Utility;
import com.klustron.cdc.ReqObjectBase;
import com.klustron.cdc.RespObjectBase;

public class TestCDC {

    public static String cdcipport = "192.168.0.16:38002";
    public static void test1() {
        System.out.println(CDCHandler.getCDCEndPoint(cdcipport));
    }

    public static void test2() throws Exception {
        String endp = CDCHandler.getCDCEndPoint(cdcipport);
        ObjectMapper om = new ObjectMapper();
        ReqObjectBase req = new ReqObjectBase(
        "1.0","", "get_leader", Utility.getTimestampString(), "test");
        String data = om.writeValueAsString(req);
        HttpClient client = HttpClient.newBuilder().version(HttpClient.Version.HTTP_1_1).build();
        System.out.println(endp);
        System.out.println(data);
        HttpRequest.BodyPublisher pub = HttpRequest.BodyPublishers.ofString(data, Charset.forName("US-ASCII"));
        //HttpRequest.BodyPublisher pub = HttpRequest.BodyPublishers.ofString(data);
        HttpRequest httpReq = HttpRequest.newBuilder().uri(URI.create(endp))
                .POST(pub).build();
        HttpResponse<String> httpRep = client.send(httpReq, HttpResponse.BodyHandlers.ofString());
        String ret = httpRep.body();
        System.out.println(ret);
        RespObjectBase respobj = om.readValue(ret, RespObjectBase.class);
        System.out.println(respobj.toString());
    }
    public static void main(String[] args) throws Exception {
        // TODO Auto-generated method stub
        // test1();
        test2();
    }

}
