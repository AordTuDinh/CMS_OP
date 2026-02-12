location /nginx_status {
    stub_status;
}

error_page 404 =200 @mip;
location @mip {
    return 200 '{
        "status": 5,
        "desc": "Maintenance in progress.\\nPlease come back later.",
        "endAt": "~30 minutes",
        "link": "https://ninneko.com"
    }';
}

error_page 429 =200 @limit;
location @limit {
    return 200 '{
        "status": 429,
        "desc": "There are too many login attempts right now.\\nPlease wait a while."
    }';
}


# MIP: change "/" to "/notfound"
location / {
    include conf.d/common.inc;
}

location /loginGosu {
#    allow 42.112.16.155;   # VPN
#    allow 222.252.29.3;    # K2
#    allow 14.161.48.216;   # Gosu
#    allow 222.252.17.66;   # Gosu
#    allow 42.112.47.229;
#    deny  all;
#    error_page 403 =200 @mip;

    limit_req zone=my_limit_1 burst=70 nodelay;
    limit_req_status 429;

    include conf.d/common.inc;
}

# MIP (DB off): change "/sub_false" to "/sub"
location /sub_false {
    return 200 '{ "interstitial_ads": false }';
}
location /sub {
    deny  17.0.0.0/8;           # Apple
    deny  202.143.92.128/25;    # Bandai JP
    deny  210.176.50.128/25;    # Bandai HK
    allow all;
    error_page 403 =200 @game_fake;
    include conf.d/common.inc;
}
location @game_fake {
    return 200 '{ "interstitial_ads": true }';
}

location /specialEventIcons {
    include conf.d/cache.inc;
}
location /popupEvent {
    include conf.d/cache.inc;
}

location /pack5 {
    error_page 418 = @cp_test_check_ip; # @nocache;
    #if ( $arg_cp = "test" ) { return 418; }
    include conf.d/cache.inc;
}
location @nocache {
    include conf.d/common.inc;
}
location @cp_test_check_ip {
    allow 42.112.16.155;    # VPN
    allow 222.252.29.3;     # K2
    allow 27.79.162.132;    # Khuong
    allow 182.172.64.50;    # Tuyen
    allow 14.161.48.216;    # Gosu
    allow 1.53.114.4;       # Hoang
    allow 113.23.17.33;     # Tuyen
    allow 118.71.172.134;   # Hung
    deny  all;
    include conf.d/common.inc;
}
