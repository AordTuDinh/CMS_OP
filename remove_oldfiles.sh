#!/bin/bash
cd `dirname $0`

truncate -s 0 /var/lib/docker/containers/*/*-json.log
#truncate -s 0 /home/docker/php/nginx/logs/*
truncate -s 0 nginx/logs/*

cd logs
find . -maxdepth 1 -type f -mtime +10 -name "access_log.*" -print -delete
