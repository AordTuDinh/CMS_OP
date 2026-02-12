package net.k2.myg.bean;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

import java.io.Serializable;

public interface Response extends Serializable {

    @Data
    class Type1 implements Response {
        private int _code;
        private String _message;
        private Object _data;
    }

    @Data
    class Type2 implements Response {
        private int _code;
        private String _message;
        private _Data2 _data;
    }

    @Data
    @JsonIgnoreProperties(ignoreUnknown = true)
    class _Data2 {
        private String code;
        private String access_token;
        private String expires;
        @JsonProperty("User")
        private String User;
        @JsonProperty("UserId")
        private String UserId;
    }

    @Data
    class Type3 implements Response {
        private int _code;
        private String _message;
        private _Data3 _data;
    }

    @Data
    @JsonIgnoreProperties(ignoreUnknown = true)
    class _Data3 {
        @JsonProperty("BillingCardLogId")
        private String BillingCardLogId;
        @JsonProperty("CardMoney")
        private int CardMoney;
        @JsonProperty("Description")
        private String Description;
        @JsonProperty("Money")
        private int Money;
        @JsonProperty("ResponseStatus")
        private int ResponseStatus;
        @JsonProperty("TransId")
        private String TransId;
    }

    @Data
    class Type4 implements Response {
        private int _code;
        private String _message;
        private _Data4 _data;
    }

    @Data
    @JsonIgnoreProperties(ignoreUnknown = true)
    class _Data4 {
        @JsonProperty("Id")
        private int Id;
        @JsonProperty("Name")
        private String Name;
        @JsonProperty("Link")
        private String Link;
        @JsonProperty("Picture")
        private String Picture;
        @JsonProperty("AccountName")
        private String AccountName;
        @JsonProperty("Birthday")
        private String Birthday;
        @JsonProperty("Gender")
        private int Gender;
        @JsonProperty("Email")
        private String Email;
        @JsonProperty("Mobile")
        private String Mobile;
        @JsonProperty("PublicName")
        private String PublicName;
        @JsonProperty("address")
        private String address;
    }

    @Data
    class Type5 implements Response {
        private int _code;
        private String _message;
        private _Data5 _data;
    }

    @Data
    @JsonIgnoreProperties(ignoreUnknown = true)
    class _Data5 {
        @JsonProperty("ResponseStatus")
        private int ResponseStatus;
        @JsonProperty("TotalGameBalance")
        private int TotalGameBalance;
    }

    @Data
    @JsonIgnoreProperties(ignoreUnknown = true)
    class Type6 implements Response {
        @JsonProperty("Code")
        private int Code;
        @JsonProperty("Message")
        private String Message;
        @JsonProperty("UrlCharging")
        private String UrlCharging;
    }
}
