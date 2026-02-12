#!/bin/bash
cd $(dirname $0)

seconds=$1
[[ -z "$seconds" ]] && echo "<seconds> is empty!" && exit

file=conf.d/cache.inc
[[ ! -f "$file" ]] && echo "File '$file' does not exist!" && exit

sed -r -i "s/proxy_cache_valid any [0-9]+s;/proxy_cache_valid any ${seconds}s;/" "$file"
docker exec one-api-nginx nginx -s reload
