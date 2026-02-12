#!/bin/sh
cd `dirname $0`

# !! traefik is not working
# Start the proxy first: docker-compose up -d

if [ $(docker ps -f name=blue -q) ]; then # "blue" is running
    ENV="green"
    OLD="blue"
else
    ENV="blue"
    OLD="green"
fi

dir=$(basename $PWD)
cd ..
echo "Starting '$ENV' container"
docker-compose -p $ENV -f $dir/docker-compose.deploy.yml up -d

echo "Waiting..."
sleep 2s

echo "Stopping '$OLD' container"
docker-compose -p $OLD -f docker-compose.deploy.yml stop
