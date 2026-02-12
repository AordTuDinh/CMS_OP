package net.k2.component;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import net.k2.App;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.SpringApplicationConfiguration;
import org.springframework.test.context.junit4.SpringJUnit4ClassRunner;

@RunWith(SpringJUnit4ClassRunner.class)
@SpringApplicationConfiguration(classes = App.class)
@SuppressWarnings("SpringJavaAutowiringInspection")
public class LangTest {

    @Autowired
    private ObjectMapper mapper;

    @Test
    public void test1() {
        System.out.println(Lang.get("test.lang.0"));
        System.out.println(Lang.get("test.lang.1"));
        System.out.println(Lang.get("test.lang.1", "A"));
        System.out.println(Lang.get("test.lang.2"));
        System.out.println(Lang.get("test.lang.2", "A"));
        System.out.println(Lang.get("test.lang.2", "A", "B"));
        System.out.println(Lang.get("test.lang.2", "A", "B", 99));
        System.out.println(Lang.get("test.lang.2", 99, "A", "B"));
    }

    @Test
    public void test2() {
        System.out.println(Lang.key(new Object[]{"test.lang.2", 'A', 99}));
        System.out.println(Lang.value(new Object[]{"test.lang.2", 'A', 99}));
    }

    @Test
    public void test3() throws JsonProcessingException {
        String json = mapper.writeValueAsString(new Object[]{"you're.now.vip", 77});
        System.out.println(json);
        System.out.println(Lang.get("test.lang.2", json, 99));
    }
}
