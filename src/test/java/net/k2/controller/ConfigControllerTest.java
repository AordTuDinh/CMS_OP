package net.k2.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import net.k2.controller.bean.Config;
import org.junit.Test;

import java.io.IOException;

public class ConfigControllerTest {

    @Test
    public void testJson2Obj() throws IOException {
        ObjectMapper mapper = new ObjectMapper();
        String s = "{\"format\":\"PW NAP [username]\",\"recipient\":\"9799\"}";
        Config.Sms o = mapper.readValue(s, Config.Sms.class);
        System.out.println(o);
    }

}
