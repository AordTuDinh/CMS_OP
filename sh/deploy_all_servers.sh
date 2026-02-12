#!/bin/bash
cd $(dirname $0)

test=false
restart=true

if [[ $test = false ]]; then
    servers="60 39 141 db62"
else
    servers=60
fi

for x in $servers; do
    echo
    echo "========================================"
    echo Server [${x}]
    echo "========================================"
    host=gosu${x}

    local_root=/home/truong/Projects/K2/one-api/
    remote_root=${host}:/home/one-api/
    unison_config_file="320 - ${host} - one-api"
    echo
    echo "******************************"
    echo "Unison [${local_root}] -> [${remote_root}]..."
    unison -batch -force /home/truong/Projects/K2/one-api/ "${unison_config_file}"
    sleep 0.1

    echo
    if [[ $test = false ]]; then
        ssh ${host} /home/one-api/sh/sync_instances.sh
    fi

    echo
    if [[ $restart = true ]]; then
        ssh ${host} /home/one-api/sh/restart_instances.sh
    fi
    sleep 0.1
done
