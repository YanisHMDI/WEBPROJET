#!/usr/bin/env bash
# Lance Eureka, deux instances de servicea (8081 et 8083) et serviceb (8082), puis montre la découverte.
set -euo pipefail
cd "$(dirname "$0")"
mkdir -p logs
mvn -B -q package -DskipTests
java -jar eurekaserver/target/eurekaserver.jar > logs/eureka.log 2>&1 &
until curl -sf localhost:8761/ >/dev/null; do sleep 1; done
PORT=8081 java -jar servicea/target/servicea.jar > logs/servicea-8081.log 2>&1 &
PORT=8083 java -jar servicea/target/servicea.jar > logs/servicea-8083.log 2>&1 &
java -jar serviceb/target/serviceb.jar > logs/serviceb.log 2>&1 &
echo "Tableau de bord Eureka : http://localhost:8761"
echo "Service B             : http://localhost:8082/helloEureka   et   /helloEureka/lb"
echo "Arrêt                 : pkill -f 'eurekaserver.jar|servicea.jar|serviceb.jar'"
