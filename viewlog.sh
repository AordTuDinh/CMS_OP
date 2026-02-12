#!/usr/bin/env bash

cd `dirname $0`

today=`date +%F`
path1=logs/{spring.log,all.log,scheduling.log,*.${today}.log}
path2=/tmp/tomcat.*/logs/*.${today}.log

eval ls -la ${path1} ${path2}
printf '%s\n' --------------------
for f in $(eval ls ${path1} ${path2}); do
    less -n -S +G ${f}
done
