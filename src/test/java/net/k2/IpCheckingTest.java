package net.k2;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.SpringApplicationConfiguration;
import org.springframework.test.context.junit4.SpringJUnit4ClassRunner;

@RunWith(SpringJUnit4ClassRunner.class)
@SpringApplicationConfiguration(classes = App.class)
public class IpCheckingTest {

    @Autowired
    private IpChecking ipChecking;

    @Test
    public void test() throws Exception {
        String[] arr = new String[]{
                // vietnam
                "113.23.26.149",
                "210.211.101.121",
                "115.84.178.84",
                "45.117.156.0",
                // foreign
                "104.199.237.228",
                "104.199.152.198",
                "104.155.210.140",
                "43.251.180.1",
                "198.180.152.0",
                // Reserved IP addresses
                "127.0.0.1",
                "::1",
                "192.168.1.100",
                "0.0.0.1",
                "10.0.0.1",
                //
                "100.64.0.0",
                "100.73.165.247",
                "100.98.3.108",
                "100.71.159.104"
        };

        for (String i : arr) {
            System.out.println(String.format("%s: %s", i, ipChecking.isFromVietnam(i)));
        }
    }

}
