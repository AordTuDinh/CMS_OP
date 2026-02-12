#!/bin/bash

cd /home/one-api
image=one-api
echo "Building image '$image'..."
docker build -t $image .

dir=/home/one-api_2/nginx/2

[ ! -d "$dir" ] && echo "Folder '$dir' does not exist!" && exit

cd $dir

exPort=8910
cd ../..
container=${image}-${exPort}
echo "Removing container '$container'..."
docker rm -f $container
echo "Starting container '$container', port '$exPort', from image '$image'..."
docker run \
        -d \
        --name=$container \
        -v $PWD:/root/app \
        -v $HOME/.m2:/root/.m2 \
        --net=host \
        --restart=unless-stopped \
        --log-driver=none \
        $image $exPort
