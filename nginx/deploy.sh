#!/bin/bash
cd `dirname $0`

image=one-api
port1=9031
port2=9032

confFile="conf.d/blue-green.conf"
oldPort=$port1
newPort=$port2
if grep -q "$newPort" $confFile; then # Found new -> swap old<->new
    tmp=$newPort
    newPort=$oldPort
    oldPort=$tmp
fi

echo "Old port: $oldPort"
echo "New port: $newPort"

echo "Replace ':$oldPort' with ':$newPort' in file '$confFile'"
sed -i "s/:$oldPort/:$newPort/g" $confFile

container=${image}-${newPort}
echo "Restarting container '$container'..."
docker restart $container

echo "Waiting for container '$container' to start completely..."
## curl version:
#timeout 45 sh -c 'until $(curl -X GET --output /dev/null --silent --head --fail $0); do printf "."; sleep 1; done' http://localhost:$newPort/...
## netcat version:
#timeout 45 sh -c 'until nc -z $0 $1; do printf "."; sleep 1; done' localhost $newPort
## pure bash version:
timeout 45 bash -c 'until printf "" 2>>/dev/null >>/dev/tcp/$0/$1; do printf "."; sleep 1; done' localhost $newPort
echo " OK"

container=${image}-nginx
echo "Check Nginx configuration for correct syntax:"
docker exec $container nginx -t
echo "Reload Nginx inside Docker container:"
docker exec $container nginx -s reload
#docker kill -s HUP $container # because reload is a HUP signal anyway

#: '
sleep 1
container=${image}-$oldPort
echo "Stopping container '$container'..."
docker stop $container
#'

echo "Done."
