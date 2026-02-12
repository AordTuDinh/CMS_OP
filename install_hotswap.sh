#!/bin/sh

cd /opt
curl -OL https://github.com/dcevm/dcevm/releases/download/light-jdk8u181%2B2/DCEVM-8u181-installer-build2.jar
curl -OL https://github.com/HotswapProjects/HotswapAgent/releases/download/RELEASE-1.3.0/hotswap-agent-1.3.0.jar

mv hotswap-agent-1.3.0.jar hotswap-agent.jar

mkdir DCEVM
unzip DCEVM-8u181-installer-build2.jar -d DCEVM
mkdir /usr/local/openjdk-8/jre/lib/amd64/dcevm
cp DCEVM/linux_amd64_compiler2/product/libjvm.so /usr/local/openjdk-8/jre/lib/amd64/dcevm

java -version -XXaltjvm=dcevm
