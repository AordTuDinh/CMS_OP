package net.k2.component;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.commons.lang3.ArrayUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.MessageSource;
import org.springframework.context.NoSuchMessageException;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.context.support.MessageSourceAccessor;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.Arrays;

@Component
public class Lang {

    private static MessageSourceAccessor accessor;
    private static ObjectMapper mapper;

    private static boolean I18N_RETURN_KEY;

    @Value("${i18n_return_key}")
    public void setStatic(boolean value) {
        Lang.I18N_RETURN_KEY = value;
    }

    @Autowired
    public Lang(MessageSource messageSource,
                ObjectMapper mapper) {
        accessor = new MessageSourceAccessor(messageSource, LocaleContextHolder.getLocale());
        Lang.mapper = mapper;
    }


    public static String get(String code, Object... args) {
        if (code == null) return "";
        code = code.replace("{}", "{0}");
        if (I18N_RETURN_KEY) {
            return key(code, args);
        } else {
            return value(code, args);
        }
    }

    public static String key(String code, Object... args) {
        try {
            if ("".equals(code)) {
                return "";
            } else if (args == null) {
                return mapper.writeValueAsString(code);
            } else {
                return mapper.writeValueAsString(ArrayUtils.insert(0, args, code));
            }
        } catch (JsonProcessingException e) {
            return code;
        }
    }

    public static String value(String code, Object... args) {
        try {
            if (args != null) {
                try {
                    for (int i = 0, argsLength = args.length; i < argsLength; i++) {
                        Object arg = args[i];
                        String str = String.valueOf(arg);
                        if (str.startsWith("[")) { // Placeholder is json, need to dig down deeper
                            Object[] objs = mapper.readValue(str, Object[].class);
                            args[i] = value(objs);
                        }
                    }
                } catch (IOException ignored) {
                }
            }
            return accessor.getMessage(code, args);
        } catch (NoSuchMessageException e) {
            //return MessageFormat.format(code, args);
            return String.valueOf(code);
        }
    }


    public static String get(Object[] strs) {
        int len = strs.length;
        if (len == 1) {
            return get((String) strs[0]);
        } else {
            return get((String) strs[0], Arrays.copyOfRange(strs, 1, len));
        }
    }

    public static String key(Object[] strs) {
        if (strs == null) return null;
        int len = strs.length;
        if (len == 1) {
            return key((String) strs[0]);
        } else {
            return key((String) strs[0], Arrays.copyOfRange(strs, 1, len));
        }
    }

    public static String value(Object[] strs) {
        if (strs == null) return null;
        int len = strs.length;
        if (len == 1) {
            return value((String) strs[0]);
        } else {
            return value((String) strs[0], Arrays.copyOfRange(strs, 1, len));
        }
    }
}
