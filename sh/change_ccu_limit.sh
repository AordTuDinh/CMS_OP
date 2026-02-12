#!/bin/bash
cd $(dirname $0)

ccu=$1
[[ -z "$ccu" ]] && echo "<ccu> is empty!" && exit

for x in 60 39; do
    echo
    echo "========================================"
    echo Server [$x]
    echo "========================================"
    host=gosu$x
    for y in one-api one-api_2; do
        file=/home/$y/src/main/resources/application.properties
        ssh $host sed -r -i "s/ccu_limit=[0-9]+/ccu_limit=$ccu/" "$file"
    done
done

#./deploy_all_servers.sh
