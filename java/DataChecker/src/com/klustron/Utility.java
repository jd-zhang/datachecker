package com.klustron;

import java.time.Clock;

public class Utility {

    public static String getTimestampString() {
        return Long.toString(Clock.systemDefaultZone().millis() / 1000);
    }

    public static void test1() {
         System.out.println(getTimestampString());
    }

    public static void main(String[] args) {
        test1();
    }

}



