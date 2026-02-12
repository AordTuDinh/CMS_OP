package net.k2.config;

import net.k2.IpChecking;
import net.k2.PoisonWord;
import net.k2.dao.MiscDao;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class MiscConfig {

    @Autowired
    private MiscDao miscDao;

    @Bean
    public PoisonWord poisonWord() {
        PoisonWord poisonWord = new PoisonWord();
        poisonWord.setLoadFrom(PoisonWord.LoadFrom.NONE);
        poisonWord.setMiscDao(miscDao);
        poisonWord.load();
        return poisonWord;
    }

    @Bean
    public IpChecking ipChecking() {
        IpChecking ipChecking = new IpChecking();
        ipChecking.load1();
        ipChecking.load2();
        return ipChecking;
    }
}
