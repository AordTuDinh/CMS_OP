echo "========================================"
echo "PHP"
echo "========================================"
url=http://103.9.206.60/nginx_status
echo $url
curl $url
echo

echo "========================================"
echo "Event APIs"
echo "========================================"
for x in 2 3 4 6 7; do
    url="http://api$x.one.grepgame.com:65002/nginx_status"
    echo $url
    curl $url
    echo
done

echo "========================================"
echo "Login APIs"
echo "========================================"
for x in "" 4; do
    url="https://api$x.one.grepgame.com:9030/nginx_status"
    echo $url
    curl $url
    echo
done

echo "========================================"
echo "Game APIs"
echo "========================================"
for x in 59 139 152 180 183 185  113 111; do
    url="http://103.9.206.$x:7001/nginx_status"
    echo $url
    curl $url
    echo
done
