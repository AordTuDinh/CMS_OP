#!/bin/bash
cd `dirname $0`

image=one-api
port1=9031
port2=9032
inPort=9030

echo "Starting proxy..."
docker-compose --project-name=$image up -d --force-recreate # --project-name must be unique
docker-compose --project-name=$image ps
: '
docker run \
        -d \
        --name=one-api-nginx \
        -e TZ=Asia/Ho_Chi_Minh \
        -v $PWD/conf.d:/etc/nginx/conf.d:ro \
        -v $PWD/logs:/var/log/nginx \
        -v $PWD/cache:/var/cache/nginx \
        -v $PWD/pid:/var/run \
        -v /etc/letsencrypt:/etc/letsencrypt \
        -v /home/docker/php/nginx/ssl:/etc/nginx/ssl \
        -p 9030:9030 \
        --net=host \
        --restart=unless-stopped \
        --log-driver=none \
        nginx:1-alpine
'

dir=$(basename $PWD)
cd .. # Go to parent dir
echo "Building image '$image'..."
docker build -t $image .

for exPort in $port1 $port2; do
    container=${image}-${exPort}
    echo "Removing container '$container'..."
    docker rm -f $container
    echo "Starting container '$container', port '$exPort', from image '$image'..."
    docker run \
            -d \
            --name=$container \
            -v $PWD:/root/app \
            -v $HOME/.m2:/root/.m2 \
            -p 127.0.0.1:$exPort:$inPort \
            --net=host \
            --restart=unless-stopped \
            --log-driver=none \
            $image $exPort # -> ./run.sh 9031
done

cd -
./deploy.sh

echo "Done."
