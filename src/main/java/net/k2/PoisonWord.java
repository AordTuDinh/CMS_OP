package net.k2;

import net.k2.dao.MiscDao;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.ClassPathResource;

import java.io.BufferedReader;
import java.io.FileReader;
import java.io.IOException;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

public class PoisonWord {

    public enum LoadFrom {NONE, FILE, DB}

    private final Logger log = LoggerFactory.getLogger(this.getClass());

    private List<String> result;
    private LoadFrom loadFrom;
    private MiscDao miscDao;

    public void load() {
        result = new ArrayList<>();
        switch (loadFrom) {
            case FILE:
                Instant start = Instant.now();
                try (BufferedReader in = new BufferedReader(new FileReader(new ClassPathResource("poisonwords.txt").getFile()))) {
                    String line;
                    while ((line = in.readLine()) != null) {
                        result.add(line);
                    }
                } catch (IOException ignored) {
                }
                Instant end = Instant.now();
                log.info("Time to load Poison Words from FILE: " + Duration.between(start, end));
                break;
            case DB:
                start = Instant.now();
                result = miscDao.selectAllPoisonWords();
                end = Instant.now();
                log.info("Time to load Poison Words from DB: " + Duration.between(start, end));
                break;
            case NONE:
                log.info("!!Poison Words shall not be used");
                break;
        }
        log.info("Total number of loaded words: " + result.size());
    }

    public boolean isIn(String input) {
        if (!Util.isEmpty(input)) {
            for (String i : result) {
                if (input.contains(i)) {
                    return true;
                }
            }
        }
        return false;
    }

    public boolean contains(String input) {
        return result.contains(input);
    }

    public void setMiscDao(MiscDao miscDao) {
        this.miscDao = miscDao;
    }

    public void setLoadFrom(LoadFrom loadFrom) {
        this.loadFrom = loadFrom;
    }

}
