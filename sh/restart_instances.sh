#!/bin/bash
cd $(dirname $0)

for x in $(docker ps --format '{{.Names}}' | grep 'one-api-'); do
    [ "$x" = "one-api-nginx" ] && continue # exclude
    echo "Restarting container '$x'..."
    docker restart $x
done
