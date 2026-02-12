package net.k2.controller.bean;

import org.junit.Test;

public class GreetingTest {

    @Test
    public void test() {
        Greeting greeting = new Greeting(99, "show me");
        System.out.println(greeting);
    }

}
