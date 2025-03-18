package test;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
public class TestHttpClient {

    public static void test1() throws Exception {
        String urlstr="http://192.168.0.148:58001/raft_stat";
        URL url = new URL(urlstr);
        HttpURLConnection ucon = (HttpURLConnection)url.openConnection();
        ucon.setRequestMethod("GET");
        BufferedReader reader = new BufferedReader(new InputStreamReader(ucon.getInputStream()));
        String line = null;
        while(true) {
            line = reader.readLine();
            if (line == null) {
                break;
            }
            System.out.print(line);
        }
        reader.close();
        ucon.disconnect();
    }




    public static void main(String[] args) {
        // TODO Auto-generated method stub
        try {
            test1();
        } catch(Exception ex) {

        }
    }

}
