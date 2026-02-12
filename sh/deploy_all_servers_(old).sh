#!/bin/bash
cd `dirname $0`

for x in 60 39; do
    echo
    echo "========================================"
    echo Server [${x}]
    echo "========================================"
    host=gosu${x}
    local_root=/home/truong/Projects/K2/one-api/

    # 1
    remote_root=${host}:/home/one-api/
    unison_config_file="320 - ${host} - one-api"
    echo
    echo "******************************"
    echo "Unison [${local_root}] -> [${remote_root}]..."
    unison -batch -force /home/truong/Projects/K2/one-api/ "${unison_config_file}"
    echo
    ssh ${host} /home/one-api/nginx/deploy.sh

    # 2
    remote_root=${host}:/home/one-api_2/
    unison_config_file="320 - ${host} - one-api_2"
    echo
    echo "******************************"
    echo "Unison [${local_root}] -> [${remote_root}]..."
    unison -batch -force /home/truong/Projects/K2/one-api/ "${unison_config_file}"
    echo
    container=one-api-8910
    echo "Restarting container '$container'..."
    ssh ${host} docker restart ${container}
    sleep 0.1
done
