#!/bin/sh

cd `dirname $0`

proc_name="one-api"
pkill -f "$proc_name"

export MAVEN_OPTS=""
export MAVEN_OPTS="$MAVEN_OPTS -Dmaven.main.skip=true" # Skip compile
export MAVEN_OPTS="$MAVEN_OPTS -DskipTests=true"
export MAVEN_OPTS="$MAVEN_OPTS -Duser.timezone=Asia/Ho_Chi_Minh"
export MAVEN_OPTS="$MAVEN_OPTS -Djava.security.egd=file:/dev/./urandom"

jrebel=false
if [ "$jrebel" = true ] ; then
    JREBEL_JAR="/opt/jrebel/jrebel.jar"
    export MAVEN_OPTS="$MAVEN_OPTS -javaagent:$JREBEL_JAR -noverify"
    export MAVEN_OPTS="$MAVEN_OPTS -Drebel.spring_data_plugin=true"
fi

hotswap=false
if [ "$hotswap" = true ] ; then
    HOTSWAP_JAR="/opt/hotswap-agent.jar"
    export MAVEN_OPTS="$MAVEN_OPTS -XXaltjvm=dcevm"
    export MAVEN_OPTS="$MAVEN_OPTS -javaagent:$HOTSWAP_JAR=autoHotswap=true -noverify"
fi

springloaded=false
if [ "$springloaded" = true ] ; then
    SPRINGLOADED_JAR="/opt/springloaded.jar"
    export MAVEN_OPTS="$MAVEN_OPTS -javaagent:$SPRINGLOADED_JAR -noverify"
fi

screen -fn -dm -U -S ${proc_name} \
        ./mvnw \
        spring-boot:run \
        -Dproc_name="$proc_name"

screen -ls

screen -r ${proc_name}
