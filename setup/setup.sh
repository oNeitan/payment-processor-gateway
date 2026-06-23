#!/bin/bash

ENV_MAX_REQUESTS=""

export K6_WEB_DASHBOARD=true
export K6_WEB_DASHBOARD_PORT=5665
export K6_WEB_DASHBOARD_PERIOD=2s
export K6_WEB_DASHBOARD_OPEN=true
export K6_WEB_DASHBOARD_EXPORT='report.html'

startContainers() {
    echo "starting containers"
    pushd ./payment-processor > /dev/null
        docker compose up --build -d 1> /dev/null 2>&1
    popd > /dev/null
    pushd . > /dev/null
        services=$(docker compose config --services | wc -l)
        echo "" > docker-compose.logs
        nohup docker compose up --build >> docker-compose.logs &
    popd > /dev/null
    #expectedServicesUp=$(( services + 4 ))
    #servicesUp=$(docker ps | grep ' Up ' | wc -l)
}

stopContainers() {
    echo "stopping containers"
    pushd ./payment-processor
        docker compose down -v --remove-orphans
        docker compose rm -s -v -f
        sudo find * -group root | xargs sudo rm -rf
    popd > /dev/null
    pushd . > /dev/null
        docker compose down --volumes > /dev/null
    popd > /dev/null
}

startLoadTest() {
    echo "starting tests"
    if [ -n "$MAX_REQUESTS" ]; then
    ENV_FLAG="-e MAX_REQUESTS=$MAX_REQUESTS"
    fi

    pushd ./rinha-test > /dev/null
        k6 run $ENV_FLAG rinha.js
    popd > /dev/null
    echo "tests finished"
} 

# echo "starting setup script"
# startContainers
# sleep 10
# startLoadTest
# sleep 5
 stopContainers
# echo "setup script finished"

