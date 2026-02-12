#!/bin/sh
cd `dirname $0`

docker run \
    --rm \
    -e TZ=Asia/Ho_Chi_Minh \
    -v $(pwd)/conf.d:/etc/nginx/conf.d \
    -v /home/docker/certbot/letsencrypt:/etc/letsencrypt \
    -v /home/docker/php/nginx/ssl:/etc/nginx/ssl \
    nginx:1-alpine \
    nginx -t
