#!/bin/bash
cd $(dirname $0)

dir1=/home/one-api/
for x in {2..10}; do
    dirN=/home/one-api_$x/
    if [ -d "$dirN" ]; then
        echo "Syncing '$dir1' -> '$dirN'..."
        rsync -a "$dir1" "$dirN" --exclude logs/ --exclude cache/cache/ --exclude '*.log'
    fi
done
