package net.k2;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.SpringApplicationConfiguration;
import org.springframework.test.context.junit4.SpringJUnit4ClassRunner;

@RunWith(SpringJUnit4ClassRunner.class)
@SpringApplicationConfiguration(classes = App.class)
public class PoisonWordTest {

    @Autowired
    private PoisonWord poisonWord;

    @Test
    public void test() throws Exception {
        String[] arr = new String[]{
                "!!ćØŅgÜaŅ",
                "3!3ćΓr!ć ŠhØćk",
                "abc",
                "test007",
                "007",
                "Ho Tri Minh",
                "Hồ Chí Minh",
                "Ho Chi Minh vo dich",
                "Tran Duc Minh",
                "Dang cong san",
                "$$$ Dang cong saN $$$",
                "congsan",
                "DCM",
                "D.C.M",
                "D..C..M",
                "|||",
                "{}",
                "{\"id\":\"\",\"email\":\"\",\"dob\":\"\",\"name\":\"\"}",
                "{\"id\":\"123\",\"email\":\"ngango@gmail.com\",\"dob\":\"26/09/1983\",\"name\":\"Ho Chi Tich\"}"
        };
        for (String i : arr) {
            System.out.println(String.format("%1$-30s : isIn()      = %2$10s", i, poisonWord.isIn(i)));
            System.out.println(String.format("%1$-30s : contains()  = %2$10s", i, poisonWord.contains(i)));
        }
    }

}
