package net.k2;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.ClassPathResource;

import java.io.BufferedReader;
import java.io.FileReader;
import java.io.IOException;
import java.net.UnknownHostException;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

public class IpChecking {

    private final Logger log = LoggerFactory.getLogger(this.getClass());

    private List<String> vietnamIpBlocks;
    private List<String> singaporeGoogleIpBlocks;

    public void load1() {
        vietnamIpBlocks = new ArrayList<>();
        // Add Reserved IP addresses
        try (BufferedReader in = new BufferedReader(new FileReader(new ClassPathResource("reserved-ip.txt").getFile()))) {
            String line;
            while ((line = in.readLine()) != null) {
                vietnamIpBlocks.add(line);
            }
        } catch (IOException ignored) {
        }
        Instant start = Instant.now();
        try (BufferedReader in = new BufferedReader(new FileReader(new ClassPathResource("vn-ip.txt").getFile()))) {
            String line;
            while ((line = in.readLine()) != null) {
                vietnamIpBlocks.add(line);
            }
        } catch (IOException ignored) {
        }
        Instant end = Instant.now();
        log.info("Time to load VIETNAM IP blocks: " + Duration.between(start, end));
        log.info("     Total number of IP blocks: " + vietnamIpBlocks.size());
    }

    public void load2() {
        singaporeGoogleIpBlocks = new ArrayList<>();
        Instant start = Instant.now();
        try (BufferedReader in = new BufferedReader(new FileReader(new ClassPathResource("sg_google-ip.txt").getFile()))) {
            String line;
            while ((line = in.readLine()) != null) {
                singaporeGoogleIpBlocks.add(line);
            }
        } catch (IOException ignored) {
        }
        Instant end = Instant.now();
        log.info("Time to load SINGAPORE+GOOGLE IP blocks: " + Duration.between(start, end));
        log.info("              Total number of IP blocks: " + singaporeGoogleIpBlocks.size());
    }

    public boolean isFromVietnam(String ip) {
        CIDRUtils cidrUtils;
        try {
            for (String cidr : vietnamIpBlocks) {
                cidrUtils = new CIDRUtils(cidr);
                if (cidrUtils.isInRange(ip)) {
                    return true;
                }
            }
        } catch (UnknownHostException e) {
            return false;
        }
        return false;
    }

    public boolean isFromSingaporeGoogle(String ip) {
        CIDRUtils cidrUtils;
        try {
            for (String cidr : singaporeGoogleIpBlocks) {
                cidrUtils = new CIDRUtils(cidr);
                if (cidrUtils.isInRange(ip)) {
                    return true;
                }
            }
        } catch (UnknownHostException e) {
            return false;
        }
        return false;
    }
}
