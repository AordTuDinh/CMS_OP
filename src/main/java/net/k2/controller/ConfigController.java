package net.k2.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import net.k2.Const;
import net.k2.IpChecking;
import net.k2.Util;
import net.k2.controller.bean.Config;
import net.k2.dao.ConfigDao;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.client.RestTemplate;

import javax.servlet.http.HttpServletRequest;
import java.io.File;
import java.io.IOException;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@RestController
public class ConfigController implements IController {

    private final Logger log = LoggerFactory.getLogger(this.getClass());
    private final ConfigDao configDao;
    private final ObjectMapper mapper;
    private final IpChecking ipChecking;
    private final RestTemplate newRestTemplate;

    @Value("${viet_check}")
    private Boolean VIET_CHECK;

    @Autowired
    public ConfigController(ConfigDao configDao,
                            ObjectMapper mapper,
                            IpChecking ipChecking,
                            RestTemplate newRestTemplate) {
        this.configDao = configDao;
        this.mapper = mapper;
        this.ipChecking = ipChecking;
        this.newRestTemplate = newRestTemplate;
    }

    @Cacheable(value = "config", condition = "!#noCache")
    @RequestMapping("/config")
    public Map<String, Object> config(
            @RequestParam(required = false) String cp,
            boolean noCache) throws IOException {
        Map<String, Object> map = configDao.selectConfig(cp);
        Pattern pattern = Pattern.compile(".+?:(.+)");
        String k;
        Object v;
        String s;
        Matcher matcher;
        for (Map.Entry<String, Object> entry : map.entrySet()) {
            k = entry.getKey();
            v = entry.getValue();
            if (v instanceof Config) {
                continue;
            } else {
                s = v.toString();
            }
            matcher = pattern.matcher(k);
            if (matcher.find()) {
                map.remove(k);
                k = matcher.group(1);
                map.put(k, v);
            }
            if (k.startsWith("sms_")) {
                map.put(k, mapper.readValue(s, Config.Sms.class));
            }
            if (k.equals("exchange_rates")) {
                map.put(k, mapper.readValue(s, Config.ExchangeRates.class));
            }
            if (k.equals("special_offers")) {
                map.put(k, mapper.readValue(s, Config.SpecialOffers.class));
            }
            if (k.startsWith("special_offers_first_")) {
                map.put(k, mapper.readValue(s, Config.SOFirstNap.class));
            }
            if (k.equals("special_offers_card")) {
                map.put(k, mapper.readValue(s, Config.SOCard.class));
            }
        }

        Config.ExchangeRates exchangeRates = (Config.ExchangeRates) map.get("exchange_rates");

        Config.SmsNap c = new Config.SmsNap((Config.Sms) map.get("sms_nap"));
        c.setMoney(Util.recipient2money(c.getRecipient()));
        c.setGold(Util.recipient2Koin(c.getRecipient(), exchangeRates));
        map.put("sms_nap", new Config.SmsNap[]{c});

        map.put("card_exchange_rates", new Config.Card[]{
                new Config.Card(10000, Util.card2Koin(10000, exchangeRates)),
                new Config.Card(20000, Util.card2Koin(20000, exchangeRates)),
                new Config.Card(30000, Util.card2Koin(30000, exchangeRates)),
                new Config.Card(50000, Util.card2Koin(50000, exchangeRates)),
                new Config.Card(100000, Util.card2Koin(100000, exchangeRates)),
                new Config.Card(200000, Util.card2Koin(200000, exchangeRates)),
                new Config.Card(300000, Util.card2Koin(300000, exchangeRates)),
                new Config.Card(500000, Util.card2Koin(500000, exchangeRates)),
                new Config.Card(1000000, Util.card2Koin(1000000, exchangeRates)),
                new Config.Card(2000000, Util.card2Koin(2000000, exchangeRates)),
                new Config.Card(5000000, Util.card2Koin(5000000, exchangeRates)),
        });

        return map;
    }

    @Cacheable(value = "config", key = "T(java.lang.String).format('%s.%s(%s, %s, %s, %s)', #root.target.Class.simpleName, #root.methodName, #cp, #os, #version, #operator)")
    @RequestMapping(value = {"/submitting", "/sub1"})
    public Config configSubmit1(
            String cp,
            String os,
            String version,
            String operator,
            HttpServletRequest request) {
        boolean isSubmitting = (Integer.parseInt(configDao.select("payment_enabled", cp, os, version)) == 0);
        boolean isRegisterFull = (Integer.parseInt(configDao.select("register_full", cp, os, version)) == 1);
        boolean isLoadRes = /*!isSubmitting && */(Integer.parseInt(configDao.select("load_resource", cp, os, version)) == 1);
        int inputCount = Integer.parseInt(configDao.select("input_count"));
        String paymentLatestVersion = configDao.select("payment_latest_version");

        /*
        if (!isSubmitting) {
            String ip = Util.getIp(request);
            isSubmitting = (Util.isMobile(os) && !ipChecking.isFromVietnam(ip))
                    || (Util.isAndroid(os) && !Util.isVnOperator(operator));
        }
        */

        Config.Bypass c = new Config.Bypass();
        c.setOn(isSubmitting);
        c.setRegisterFull(isRegisterFull);
        c.setLoadRes(isLoadRes);
        c.setInputCount(inputCount);
        c.setPLatestVersion(paymentLatestVersion);
        return c;
    }

    @Cacheable(value = "config", key = "T(java.lang.String).format('%s.%s(%s, %s, %s, %s, %s)', #root.target.Class.simpleName, #root.methodName, #os, #version, #op, #ip, #model)")
    @RequestMapping(value = {"/on", "/sub"}, produces = "text/plain;charset=UTF-8")
    public String configSubmit(
            String os,
            String version,
            String op,
            String ip,
            String model,
            HttpServletRequest request) {
        log.info(Util.getUrl(request));

        boolean isSubmitting;
        try {
            isSubmitting = (Integer.parseInt(configDao.select("payment_enabled", "*", os, version)) == 0);
        } catch (Exception e) {
            isSubmitting = false;
        }
        StringBuilder sb = new StringBuilder();
        sb.append("isSubmitting(DB)=").append(isSubmitting);

        boolean isPixel = !Util.isEmpty(model) && (model.toLowerCase().contains("pixel") || model.toLowerCase().contains("google"));
        sb.append(String.format("; isSubmitting(model:%s)=%s", model, isPixel));
        isSubmitting = isSubmitting || isPixel;

        if (Util.isEmpty(ip)) {
            ip = Util.getIp(request);
        }
        sb.append("; ip=").append(ip);

        if (VIET_CHECK && !isSubmitting && "ANDROID".equals(os)) {
            if (Util.convertVersion2Int(version) >= 110) {
                // IP check
                boolean isFromVietnam = ipChecking.isFromVietnam(ip);
                isSubmitting = !isFromVietnam;
                sb.append(String.format("; isSubmitting(version:%s,isFromVietnam:%s)=%s", version, isFromVietnam, isSubmitting));

                // Operator check
                //byte[] ba = Base64.getDecoder().decode(op.getBytes());
                //op = new String(ba);
                //boolean isVnOperator = Util.isVnOperator(op);
                //isSubmitting = /*!isFromVietnam && */!isVnOperator;
                //sb.append(String.format("; isSubmitting(version:%s,op:%s)=%s", version, op, isSubmitting));
            }

            if (!isSubmitting) {
                boolean isFromSingaporeGoogle = ipChecking.isFromSingaporeGoogle(ip);
                sb.append("; isFromSingaporeGoogle=").append(isFromSingaporeGoogle);
                isSubmitting = isFromSingaporeGoogle;
            }
        }
        sb.append("; isSubmitting(Final)=").append(isSubmitting);

        log.info(String.valueOf(sb));

        return isSubmitting
                ? "{\"interstitial_ads\":true,\"ads_f\":{\"admob\":0.5,\"fb\":0.25,\"vungle\":0.25}}"
                : "{\"interstitial_ads\":false,\"ads_f\":{\"admob\":0.5,\"fb\":0.25,\"vungle\":0.25}}";
        //return new Config.OnOff(isSubmitting);
    }

    @RequestMapping("/pack")
    public Config pack(
            @RequestParam Integer curPackVersion,
            String cp,
            @RequestParam String os,
            @RequestParam String version) {
        try {
            int currentVersionInt = Util.convertVersion2Int(version);
            int thresholdVersionInt = 123;
            String k = ((currentVersionInt <= thresholdVersionInt)
                    ? os
                    : (os + "|" + (thresholdVersionInt + 1)))
                    + ":pack_info";
            Config.Pack pack = mapper.readValue(configDao.select(k), Config.Pack.class);
            if (curPackVersion < pack.getPackVersion()) {
                pack.setUpdate(true);
            }
            return pack;
        } catch (Exception e) {
            return null;
        }
    }

    @RequestMapping("/pack2")
    public Config pack2(
            @RequestParam String os,
            @RequestParam String version) {
        try {
            int currentVersionInt = Util.convertVersion2Int(version);
            int thresholdVersionInt = 200;
            String k = os + "|" + thresholdVersionInt + ":pack_info";
            return mapper.readValue(configDao.select(k), Config.Pack2.class);
        } catch (Exception e) {
            return null;
        }
    }

    @Cacheable("config")
    @RequestMapping("/pack3")
    public Config[] pack3(@RequestParam String os) {
        try {
            return mapper.readValue(configDao.select(os + ":asset"), Config.Pack3[].class);
        } catch (Exception e) {
            return null;
        }
    }

    @Cacheable(value = "config", key = "T(java.lang.String).format('%s.%s(%s, %s, %s)', #root.target.Class.simpleName, #root.methodName, #os, #version, #udid)")
    @RequestMapping("/pack4")
    public Config pack4(@RequestParam String os,
                        @RequestParam(required = false) String version,
                        @RequestParam(required = false) String udid,
                        HttpServletRequest request) {
        try {
            String versionRange = getVersionRange(version);

            Config.Pack4 result = mapper.readValue(configDao.select(os + ":asset_dir"), Config.Pack4.class);
            String path = result.getDirPath();
            if (!Util.isEmpty(path)) {
                if (!Util.isEmpty(versionRange)) {
                    String urlPrefix = result.getUrlPrefix();
                    urlPrefix = urlPrefix.replace("/assets/", String.format("/assets_%s/", versionRange));
                    result.setUrlPrefix(urlPrefix);

                    path = path.replace("/assets/", String.format("/assets_%s/", versionRange));
                }

                result.setAssetFiles(getAssetFiles(path));
                result.setDirPath(null);

                if (!ipChecking.isFromVietnam(Util.getIp(request))) {
                    //result.setUrlPrefix(result.getUrlPrefix().replace("res-dtq.", "res-dtq-foreign."));
                    result.setUrlPrefix(result.getUrlPrefix().replace("res-dtq.hardcookie.com", "storage.googleapis.com/datamquoc"));
                }

                if ("123d4d59b808ad671c839937eabea9c4e1215065".equals(udid)) {
                    result.setUrlPrefix(result.getUrlPrefix().replace("/assets_swap/", "/assets_test/"));
                }

                return result;
            }
        } catch (Exception e) {
            log.error(Const.EXC_PREFIX, e);
        }
        return null;
    }

    @Cacheable("config")
    @RequestMapping("/pack5")
    public Config pack5(@RequestParam(required = false) String cp,
                        @RequestParam String os,
                        @RequestParam String version) {
        try {
            String versionRange = getVersionRange(version);
            Config.Pack5 result = mapper.readValue(configDao.select(os + ":asset_data"), Config.Pack5.class);
            String urlPrefix = result.getUrlPrefix();
            String infoFile = result.getInfoFile();
            long now = System.currentTimeMillis();
            String infoUrl = urlPrefix + infoFile + "?" + now;
            if (!Util.isEmpty(versionRange)) {
                String assetDir = "test".equals(cp)
                        ? String.format("/assets_test_%s/", versionRange)
                        : String.format("/assets_%s/", versionRange);
                urlPrefix = urlPrefix.replace("/assets/", assetDir);
                result.setUrlPrefix(urlPrefix);
                infoUrl = infoUrl.replace("/assets/", assetDir);
            }
            Config.Pack5.Asset[] assets = new Config.Pack5.Asset[]{}; // cp!='fk': always empty
            if ("fk".equals(cp) || "test".equals(cp)) {
                Instant start = Instant.now();
                assets = newRestTemplate.getForObject(infoUrl, Config.Pack5.Asset[].class);
                log.info("URL: {} ▶ Time: {}", infoUrl, Duration.between(start, Instant.now()));
                for (Config.Pack5.Asset e : assets) {
                    e.setFile(e.getFile() + "?" + now); // For caching issue
                }
            }
            result.setAssets(assets);
            return result;
        } catch (Exception e) {
            //log.error(Const.EXC_PREFIX, e);
            return Config.Pack5.builder().urlPrefix("").infoFile("").assets(new Config.Pack5.Asset[]{}).build();
        }
    }

    //@CacheEvict(value = "config", allEntries = true)
    @RequestMapping(value = "/clearCache", method = RequestMethod.GET)
    public String clearCache() {
        return "OK";
    }

    private String getVersionRange(String version) throws IOException {
        int currentVersionInt = Util.convertVersion2Int(version);
        Config.AssetVersionThresholds obj = mapper.readValue(configDao.select("asset_version_thresholds"), Config.AssetVersionThresholds.class);
        String[] thresholds = obj.getThresholds();
        String versionRange = null;
        for (String t : thresholds) {
            String[] v = t.split("-");
            int start = Util.convertVersion2Int(v[0]);
            int end = Util.convertVersion2Int(v[1]);
            if (start <= currentVersionInt && currentVersionInt <= end) {
                versionRange = t;
                break;
            }
        }
        return versionRange;
    }

    private List<String> getAssetFiles(String path) throws IOException {
        List<String> arr = new ArrayList<>();
        if (path.startsWith("http://") || path.startsWith("https://")) {
            String content = Util.sendHttpGet(path);

            Matcher matcher = Pattern.compile("<A HREF=\".+?\">(.+?)</A>", Pattern.CASE_INSENSITIVE).matcher(content);
            while (matcher.find()) {
                arr.add(matcher.group(1));
            }
            arr.remove(0); // remove the first one

        } else {
            File dir = new File(path);
            if (dir.isDirectory()) {
                File[] files = new File(path).listFiles();
                if (files != null) {
                    for (File file : files) {
                        if (file.isFile()) {
                            arr.add(file.getName());
                        }
                    }
                }
            }
        }
        return arr;
    }
}
