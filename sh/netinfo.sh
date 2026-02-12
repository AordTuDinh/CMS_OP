#!/bin/bash

cd /tmp

while true; do
  ss -an > netinfo.txt
  connections_total=$(cat netinfo.txt | wc -l)
  connections_waiting=$(grep WAIT netinfo.txt | wc -l)
  printf "$(date +%R) - Total=%6d  Waiting=%6d\n" $connections_total $connections_waiting
  sleep 3
done
