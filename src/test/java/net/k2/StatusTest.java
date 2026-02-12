package net.k2;

import org.junit.Test;

public class StatusTest {

    @Test
    public void test() {
        System.out.println(Status.ERROR);
        System.out.println(Status.ERROR.name());
        System.out.println(Status.ERROR.getValue());
    }
}
