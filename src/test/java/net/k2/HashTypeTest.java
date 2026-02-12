package net.k2;

import org.junit.Test;

public class HashTypeTest {

    @Test
    public void test() {
        System.out.println(HashType.MD5);
        System.out.println(HashType.SHA1.getValue());
        System.out.println(HashType.get(2));
    }
}
