#!/bin/bash

pushd ../.
    ./mvnw clean install
    ./mvnw package
    sudo docker buildx build -f ./src/main/docker/Dockerfile.jvm -t oneitan/payment-processor-gateway:$1 --load .
popd > /dev/null