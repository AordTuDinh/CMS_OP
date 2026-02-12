package net.k2.myg;

import net.k2.App;
import net.k2.myg.bean.Result;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.SpringApplicationConfiguration;
import org.springframework.test.context.junit4.SpringJUnit4ClassRunner;

@RunWith(SpringJUnit4ClassRunner.class)
@SpringApplicationConfiguration(classes = App.class)
public class MygApiTest {

    @Autowired
    private MygApi mygApi;

    @Test
    public void getSalt() {
        Result salt = mygApi.getSalt("truong100");
        System.out.println(salt);
        salt = mygApi.getSalt("truong01639996313");
        System.out.println(salt);
    }

    @Test
    public void register() {
        Result register = mygApi.register("fb898606460205052x", "fb898606460205052", "NULL", "192.168.x.x", "0163xxxxxx");
        System.out.println(register);
        register = mygApi.register("truong100f", "123456", "NULL", "192.168.y.y", "0163yyyyyy");
        System.out.println(register);
    }

    @Test
    public void login() {
        Result salt = mygApi.getSalt("truong100");
        System.out.println(salt);
        Result login = mygApi.login("truong100", "123456", salt.getMessage(), "0.0.0.0");
        System.out.println(login);
        login = mygApi.login("truong100", "1234567", salt.getMessage(), "0.0.0.0");
        System.out.println(login);
    }

    @Test
    public void getAccessToken() {
        Result salt = mygApi.getSalt("truong100");
        System.out.println(salt);
        Result login = mygApi.login("truong100", "123456", salt.getMessage(), "0.0.0.0");
        System.out.println(login);
        Result accessToken = mygApi.getAccessToken(login.getMessage());
        System.out.println(accessToken);
    }

    @Test
    public void updatePassword() {
        Result salt = mygApi.getSalt("truong100");
        System.out.println(salt);
        Result login = mygApi.login("truong100", "123456", salt.getMessage(), "0.0.0.0");
        System.out.println(login);
        Result accessToken = mygApi.getAccessToken(login.getMessage());
        System.out.println(accessToken);
        Result upPass = mygApi.updatePassword(accessToken.getMessage(), "truong100", "123456", "123456");
        System.out.println(upPass);
        upPass = mygApi.updatePassword(accessToken.getMessage(), "truong100a", "1234567", "123456");
        System.out.println(upPass);
    }

    @Test
    public void registerInstant() {
        Result registerInstant = mygApi.registerInstant(AccountType.FACEBOOK, "fb898606460205052x", "a@b.com", "NULL");
        System.out.println(registerInstant);
        registerInstant = mygApi.registerInstant(AccountType.INSTANT_PLAY, "dtq_2", "a1@b.com", "NULL");
        System.out.println(registerInstant);
    }

    @Test
    public void loginInstant() {
        Result loginInstant = mygApi.loginInstant(AccountType.FACEBOOK, "fb100003807594041", "a@b.com", "NULL", "0.0.0.0");
        System.out.println(loginInstant);
        loginInstant = mygApi.loginInstant(AccountType.INSTANT_PLAY, "dtq_1", "a1@b.com", "NULL", "0.0.0.0");
        System.out.println(loginInstant);
    }

    @Test
    public void updateProfile() {
        Result salt = mygApi.getSalt("truong100");
        System.out.println(salt);
        Result login = mygApi.login("truong100", "123456", salt.getMessage(), "0.0.0.0");
        System.out.println(login);
        Result accessToken = mygApi.getAccessToken(login.getMessage());
        System.out.println(accessToken);
        Result upProfile = mygApi.updateProfile(accessToken.getMessage(), "0123456789", "a@b.com");
        System.out.println(upProfile);
    }

    @Test
    public void getProfile() {
        Result salt = mygApi.getSalt("truong100");
        System.out.println(salt);
        Result login = mygApi.login("truong100", "123456", salt.getMessage(), "0.0.0.0");
        System.out.println(login);
        Result accessToken = mygApi.getAccessToken(login.getMessage());
        System.out.println(accessToken);
        Result profile = mygApi.getProfile(accessToken.getMessage());
        System.out.println(profile);
    }

    @Test
    public void topupCard() {
        Result topup = mygApi.topupCard(
                "truong100",
                "277L28N44",
                "HA0207715396",
                "VTT"
        );
        System.out.println(topup);
        topup = mygApi.topupCard(
                "truong100",
                "8085698950331",
                "07600641971",
                "VTT"
        );
        System.out.println(topup);
    }

    @Test
    public void checkCard() {
        Result check = mygApi.checkCard(
                "truong100",
                "HA0207715396",
                "VTT"
        );
        System.out.println(check);
        check = mygApi.checkCard(
                "truong100a",
                "07600641971",
                "MOBI"
        );
        System.out.println(check);
    }

    @Test
    public void getBankUrl() {
        Result result = mygApi.getBankUrl(
                "truong100",
                10000,
                "momo",
                "test77",
                2
        );
        System.out.println(result);
        result = mygApi.getBankUrl(
                "truong100",
                20000,
                "",
                "test77",
                2
        );
        System.out.println(result);
    }

    @Test
    public void inputIAPLog() {
        mygApi.inputIAPLog(
                "lahigfhfajfmhmheniiombnk.AO-J1OzmgV3Y0C8gqBpzyg1DBe-V1TFsNbIUZnbgzc92yQ-OElwJTqmpZB3VWX0rdGjsfs4brnNvIGe8WzKYDL0bxaq6h1wt1KvBfaM_XKcDen3J6mi2CLpglg0Ir0xgSCu-r9gPa2TJj-NXPfPBWHoQapKFdX1fdA",
                "truong100",
                1,
                20000
        );
        mygApi.inputIAPLog(
                "270000159691580",
                "truong100a",
                0,
                100000
        );
    }

    @Test
    public void getBalance() {
        System.out.println(mygApi.getBalance("truongnull"));
        System.out.println(mygApi.getBalance("truong100"));
    }

    @Test
    public void buyItem() {
        System.out.println(mygApi.buyItem("truong100", 999999999));
        System.out.println(mygApi.buyItem("truong100", 1));
    }
}
