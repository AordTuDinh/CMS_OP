package net.k2;

import com.google.common.collect.Lists;
import org.junit.Test;

import java.io.UnsupportedEncodingException;
import java.net.URLDecoder;
import java.net.URLEncoder;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;

public class MiscTest {

    @Test
    public void test1() {
        System.out.println(Integer.valueOf("1.1.2".replace(".", "")));
        System.out.println(Integer.valueOf("1|q"));
    }

    @Test
    public void test2() {
        for (int i = 0; i < 10; i++) {
            System.out.println(System.currentTimeMillis());
        }
    }

    @Test
    public void test3() {
        String cp = "cp4-ABC-ref2-adsf8ffgwer-yg-d";
        String[] sArr = cp.split("_", 2);
        for (String s : sArr) {
            System.out.println(s);
        }
    }

    @Test
    public void test4() {
        for (int i = 0; i < 100; i++) {
            System.out.println(RandomUtil.randomInt(0, 100));
        }
    }

    @Test
    public void test5() {
        /*
        B b = new B();
        A a = new A();
        a.b = b;
        B b1 = a.b;
        b1.i = 100;
        System.out.println(a.b.i); // == 100
        */
        B b = new B();
        A a = new A();
        b.i = 1;
        a.b = b;
        t5(a);
        System.out.println(a.b.i);
    }

    class B {
        int i = 0;
    }

    class A {
        B b;
    }

    private void t5(A a) {
        a.b.i = 5;
    }

    @Test
    public void test6() {
        System.out.println("fb123".replaceAll("^(fb|dtq_)", ""));
        System.out.println("dtq_123".replaceAll("^(fb|dtq_)", ""));
    }

    @Test
    public void test7() {
        List<String> l = null;
        for (String e : l) {
            System.out.println("OK");
        }
    }

    @Test
    public void test8() {
        String s = "|";
        String[] arr = s.split("\\|", -1);
        for (int i = 0; i < arr.length; i++) {
            System.out.println(String.format("[%s]: [%s]", i, arr[i]));
        }
    }

    @Test
    public void test9() {
        int level = 8;
        long baseExpHero = 120;
        double percentExpHero = 1.24;
        int exp = (int) Math.round(baseExpHero * (Math.pow(percentExpHero, level - 1)));
        System.out.println(exp);
    }

    @Test
    public void test10() {
        System.out.println(Integer.parseInt(""));
        System.out.println(Integer.parseInt("null"));
    }

    @Test
    public void test11() {
        System.out.println(9000 * 200000);
        System.out.println(9000f * 200000);
        System.out.println(9000 * 500000);
        System.out.println(9000 * 1000000);
        System.out.println(9000f * 1000000);
        System.out.println((long) (9000f * 1000000));
        System.out.println((int) (9000f * 1000000));
        System.out.println(9000 * 1000000 / 1000000);
        System.out.println(9000 * (1000000 / 1000000));
        System.out.println(9000 * ((float) 1500000 / 1000000));
        System.out.println((long) 9000 * (long) 1000000 / 1000000);
        System.out.println((long) 9000 * (long) 1000000);
        System.out.println(9000L * 1000000000);
    }

    @Test
    public void test12() {
        int a = Integer.parseInt("-100");
        System.out.println(a);
        a = Integer.parseInt(" -100 ");
        System.out.println(a);
    }

    @Test
    public void test13() {
        String s = "[;;1;21;5;;7;]";
        int[] i = Arrays
                .stream(s.split("[;\\[\\]]"))
                .filter(x -> !x.isEmpty())
                .mapToInt(Integer::parseInt)
                .toArray();
        System.out.println(Arrays.toString(i));
    }

    @Test
    public void test14() {
        List<String> list = Lists.newArrayList("10", "10;7", ";3;7;5;1;2;4;8;9;10;");
        List<Integer> list2 = new ArrayList<>();
        for (String e : list) {
            String[] arr = e.split(";");
            for (String j : arr) {
                if (!Util.isEmpty(j)) {
                    list2.add(Integer.valueOf(j));
                }
            }
        }

        List<Integer> result = new ArrayList<>(new HashSet<>(list2));
        System.out.println(result);
    }

    @Test
    public void test15() throws UnsupportedEncodingException {
        String s = "+J91ah0VdnQKDBdGWgAdUDUdWwIBAxMDSjkCC1pwRk09HBK5VnwS1WIEiGoxO3o0UxcDCgATPwstaWEBVXszMSQAHAwLLnZnFRwCBkVbR00dcnMaHQIEJgAgY25HW0NxLAI5b2oDFxsFHWN6fVhSQjVdGQ4AAFk8EBsKBlYJfzRYGxQfPhUZCxEKFyFVQzNKVHM5b2oOAgoJGGMWMTNLRFRycuhuZ3ZsZGljWjEyMzVUcnWSbmd/qxQZF2gsaQEYZkVFX0JUWl5IWFZEAwIfBXhKRV9eV0ZfVDQ=";
        s = URLEncoder.encode(s, "UTF-8");
        System.out.println(s);
        s = URLDecoder.decode(s, "UTF-8");
        System.out.println(s);
        s = URLDecoder.decode(s, "UTF-8");
        System.out.println(s);
    }

    @Test
    public void test16() {
        TopupType topupType = TopupType.byValue(5);
        System.out.println(topupType.name());
    }

    @Test
    public void test17() {
        System.out.println(Util.roundMonthlyCard(85000));
    }
}
