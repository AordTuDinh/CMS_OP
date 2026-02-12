package net.k2.controller.bean;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import net.k2.component.Lang;

import java.io.Serializable;
import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public interface Config extends Serializable {

    @Data
    class Sms implements Config {
        private String format;
        private String recipient;
    }

    @Data
    class SmsNap extends Sms {
        private int money;
        private int gold;

        public SmsNap(Sms s) {
            setFormat(s.getFormat());
            setRecipient(s.getRecipient());
        }
    }

    @Data
    class Card implements Config {
        private final int money;
        private final int gold;
    }

    @Data
    class ExchangeRates implements Config {
        private int sms5;
        private int sms6;
        private int sms7;
        private int smshigh10;
        private int smshigh20;
        private int smshigh30;
        private int smshigh50;
        private int smshigh100;
        private int card10;
        private int card20;
        private int card30;
        private int card50;
        private int card100;
        private int card200;
        private int card300;
        private int card500;
        private int card1000;
        private int card2000;
        private int card5000;
        private int iap1;
        private int iap2;
        private int iap5;
        private int iap10;
        private int iap20;
        private int iap30;
        private int iap50;
        private int iap70;
        private int iap100;
        private int iap220;
        private int iap450;
        private int bank10;
        private int bank20;
        private int bank30;
        private int bank50;
        private int bank100;
        private int bank200;
        private int bank300;
        private int bank500;
        private int bank1000;
        private int bank2000;
    }

    @Data
    class Server implements Config {
        private int id;
        private String address;
        private String name;
        private boolean isNew;
        private boolean isRecentLogin;
        private boolean isRecommend;
        private boolean isSelected;
        private boolean hasEvent;
        private int avatar;
        private String screenName = "";
        private int level;
    }

    @Data
    class TopupUrl implements Config {
        private String title;
        private String url;
    }

    @Data
    class AccountServer implements Config {
        private final int serverId;
        private final String serverName;
        private final String screenName;
    }

    ///
    // Special Offers
    ///
    @Data
    class SpecialOffers implements Config {
        private String fromTime;
        private String toTime;
        private String message;
    }

    @Data
    class SOFirstNap extends SpecialOffers {
        private int bonusPercent;
    }

    @Data
    class SOSms extends SOFirstNap {
    }

    @Data
    class SOCard extends SpecialOffers {
        private CardType bonusPercents;

        @Data
        public class CardType implements Serializable {
            private int card10;
            private int card20;
            private int card30;
            private int card50;
            private int card100;
            private int card200;
            private int card300;
            private int card500;
            private int card1000;
            private int card2000;
            private int card5000;
        }
    }

    @Data
    class SOIap extends SpecialOffers {
        private IapType bonusPercents;

        @Data
        public class IapType implements Serializable {
            private int iap1;
            private int iap2;
            private int iap5;
            private int iap10;
            private int iap20;
            private int iap30;
            private int iap50;
            private int iap70;
            private int iap100;
            private int iap220;
            private int iap450;
        }
    }

    @Data
    class SOBank extends SpecialOffers {
        private BankType bonusPercents;

        @Data
        public class BankType implements Serializable {
            private int bank10;
            private int bank20;
            private int bank30;
            private int bank50;
            private int bank100;
            private int bank200;
            private int bank300;
            private int bank500;
            private int bank1000;
            private int bank2000;
        }
    }

    @Data
    class SOTopupThreshold extends SpecialOffers {
        private Thresholds thresholds;

        @Data
        public class Thresholds implements Serializable {
            private int[] golds;
            private int[] bonusPercents;
        }
    }

    ///
    // Initial Config
    ///
    @Data
    class OnOff implements Config {
        private final boolean on;
    }

    @Data
    class Bypass implements Config {
        private boolean on;
        private boolean registerFull;
        private boolean loadRes;
        private int inputCount;
        private String pLatestVersion;
    }

    ///
    // Resource Loading
    ///
    @Data
    class Pack implements Config {
        private boolean update;
        private String url;
        private int size;
        private int packVersion;
    }

    @Data
    class Pack2 implements Config {
        private String url;
        private String size;
        private String packVersion;
    }

    @Data
    class Pack3 implements Config {
        private String name;
        private int vs;
        private String url;
    }

    @Data
    class Pack4 implements Config {
        private String dirPath;
        private String urlPrefix;
        private List<String> assetFiles;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    class Pack5 implements Config {
        private String urlPrefix;
        private String infoFile;
        private Asset[] assets;

        @Data
        @JsonIgnoreProperties(ignoreUnknown = true)
        public static class Asset implements Serializable {
            private int id;
            private String name;
            private String file;
            private int v;
            private String s;
        }
    }

    @Data
    class AssetVersionThresholds implements Config {
        private String[] thresholds;
    }

    @Data
    class SpecialEventIcon implements Config {
        private int type;
        private String name;
        private String icon;
        private boolean lua = false;

        public void setName(String name) {
            this.name = Lang.get(name);
        }
    }

    @Data
    class Dice implements Config {
        private String open;
        private String close;
    }

    @Data
    class Sanji implements Config {
        private String timeOpenEvent;
        private String timeEndEvent;
    }

    @Data
    class EventApi implements Config {
        private String eventListingUrl;
        private List<String> roots;
    }
}
