proxy_cache my_cache;

proxy_cache_revalidate on;
proxy_cache_min_uses 1;
proxy_cache_use_stale error timeout updating http_500 http_502 http_503 http_504;
proxy_cache_background_update on;
proxy_cache_lock on;

add_header X-Cache-Status $upstream_cache_status;

#proxy_ignore_headers Cache-Control;
proxy_cache_valid any 3s;

proxy_cache_key $request_uri;
proxy_cache_bypass $http_x_cache_update; # curl -I -H "X-Cache-Update: 1" "https://..."

include conf.d/common.inc;
