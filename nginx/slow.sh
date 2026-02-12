cd `dirname $0`
tail -f logs/*access.log | awk '$3>2'
