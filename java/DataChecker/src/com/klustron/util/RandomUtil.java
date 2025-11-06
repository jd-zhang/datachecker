package com.klustron.util;

import java.util.Random;
import java.util.concurrent.ThreadLocalRandom;

public class RandomUtil {
    public static Random rand;
    private static String letters = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmn"
            + "opqrstuvwxyz0123456789";
    private static String numbers = "0123456789";
    private static String loweralphas = "abcdefghijklmnopqrstuvwxyz";
    private static String upperalphas = "ABCDEFGHIJKLMNOPQRSTUVWXYZ";

    static {
        rand = new Random(System.currentTimeMillis());
    }

    public static void setSeed(Random seed) {
        rand = seed;
    }

    public static void setSeed(long seed) {
        rand = new Random(seed);
    }

    public static String randFixedString(int length) {
        return new String(randFixedCharArray(length));
    }

    public static String randFixedLowerAlphaString(int length) {
        return new String(randFixedLowerAlphaArray(length));
    }
    public static String randFixedUpperAlphaString(int length) {
        return new String(randFixedUpperAlphaArray(length));
    }

    public static String randFixedNumberString(int length) {
        return new String(randFixedNumberArray(length));
    }

    public static String randVarLenString(int min, int max) {
        int length = min + rand.nextInt(max + 1 - min);
        return randFixedString(length);
    }

    public static char[] randFixedCharArray(int length) {
        char[] chars = new char[length];
        for (int i = 0; i < length; i++) {
            chars[i] = letters.charAt(rand.nextInt(letters.length()));
        }
        return chars;
    }

    public static char[] randFixedNumberArray(int length) {
        char[] chars = new char[length];
        for (int i = 0; i < length; i++) {
            chars[i] = numbers.charAt(rand.nextInt(numbers.length()));
        }
        return chars;
    }

    public static char[] randFixedUpperAlphaArray(int length) {
        char[] chars = new char[length];
        for (int i = 0; i < length; i++) {
            chars[i] = upperalphas.charAt(rand.nextInt(upperalphas.length()));
        }
        return chars;
    }

    public static char[] randFixedLowerAlphaArray(int length) {
        char[] chars = new char[length];
        for (int i = 0; i < length; i++) {
            chars[i] = loweralphas.charAt(rand.nextInt(loweralphas.length()));
        }
        return chars;
    }

    public static char[] randVarLenCharArray(int min, int max) {
        int length = min + rand.nextInt(max + 1 - min);
        return randFixedCharArray(length);
    }

    public static byte[] randFixedByteArray(int length) {
        byte[] bytes = new byte[length];
        rand.nextBytes(bytes);
        return bytes;
    }

    public static byte[] randVarLenByteArray(int min, int max) {
        int length = min + rand.nextInt(max + 1 - min);
        return randFixedByteArray(length);
    }

    public static int nextInt() {
        return rand.nextInt();
    }

    public static int nextInt(int bound) {
        return rand.nextInt(bound);
    }

    public static int nextInt(int low, int high) {
        assert (high > low);
        return low + nextInt(high - low + 1);
    }

    public static long nextLong() {
        return rand.nextLong();
    }

    public static long nextLong(long bound) {
        long v = rand.nextLong();
        if (v < 0) {
            v = -v;
        }
        return v % bound;
    }

    public static long nextLong(long low, long high) {
        assert (high > low);
        return low + nextLong(high - low + 1);
    }

    public static float nextFloat() {
        return rand.nextFloat();
    }

    public static double nextDouble() {
        return rand.nextDouble();
    }

    public static String randFixedStringThreadLocal(int length) {
        return new String(randFixedCharArrayThreadLocal(length));
    }

    public static String randVarLenStringThreadLocal(int min, int max) {
        int length = min + ThreadLocalRandom.current().nextInt(max + 1 - min);
        return randFixedStringThreadLocal(length);
    }

    public static char[] randFixedCharArrayThreadLocal(int length) {
        char[] chars = new char[length];
        for (int i = 0; i < length; i++) {
            chars[i] = letters.charAt(ThreadLocalRandom.current()
                                                       .nextInt(letters.length()));
        }
        return chars;
    }

    public static char[] randVarLenCharArrayThreadLocal(int min, int max) {
        int length = min + ThreadLocalRandom.current().nextInt(max + 1 - min);
        return randFixedCharArrayThreadLocal(length);
    }

    public static byte[] randFixedByteArrayThreadLocal(int length) {
        byte[] bytes = new byte[length];
        ThreadLocalRandom.current().nextBytes(bytes);
        return bytes;
    }

    public static byte[] randVarLenByteArrayThreadLocal(int min, int max) {
        int length = min + ThreadLocalRandom.current().nextInt(max + 1 - min);
        return randFixedByteArrayThreadLocal(length);
    }

    public static int nextIntThreadLocal() {
        return ThreadLocalRandom.current().nextInt();
    }

    public static int nextIntThreadLocal(int bound) {
        return ThreadLocalRandom.current().nextInt(bound);
    }

    public static long nextLongThreadLocal() {
        return ThreadLocalRandom.current().nextLong();
    }

    public static float nextFloatThreadLocal() {
        return ThreadLocalRandom.current().nextFloat();
    }

    public static double nextDoubleThreadLocal() {
        return ThreadLocalRandom.current().nextDouble();
    }

    public static void test() {
        String str1 = randFixedString(20);
        System.out.printf("%s:%d%n", str1, str1.length());
        str1 = randFixedString(20);
        System.out.printf("%s:%d%n", str1, str1.length());
        str1 = randVarLenString(10, 20);
        System.out.printf("%s:%d%n", str1, str1.length());
        str1 = randVarLenString(20, 40);
        System.out.printf("%s:%d%n", str1, str1.length());
        str1 = randVarLenString(10, 10);
        System.out.printf("%s:%d%n", str1, str1.length());
        str1 = randVarLenString(1, 1);
        System.out.printf("%s:%d%n", str1, str1.length());

    }

    public static void test2() {
        String str1 = randFixedString(9);
        System.out.printf("%s:%d%n", str1, str1.length());
        str1 = randFixedString(12);
        System.out.printf("%s:%d%n", str1, str1.length());

    }

    public static void main(String... args) {
        //test();
        test2();
    }

}