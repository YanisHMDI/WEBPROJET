#!/usr/bin/env bash
# Lance une partie du projet sur la machine : Kafka et ZooKeeper dans Docker, les services Java en local.
#   ./lancer.sh 3.3          parties : 1 | 2 | 3.1 | 3.2 | 3.3 | 3.4
#   tableau de bord : http://localhost:8080        arrêt : ./arreter.sh
set -euo pipefail
cd "$(dirname "$0")"

VERROU=true
case "${1:-}" in
  1)   MODE=GATES ;;
  2)   MODE=NAIF ;;
  3.1) MODE=PAIRE; VERROU=false ;;
  3.2) MODE=PAIRE ;;
  3.3) MODE=JETONS ;;
  3.4) MODE=ZOOKEEPER ;;
  *)   echo "usage : $0 1|2|3.1|3.2|3.3|3.4"; exit 1 ;;
esac

./arreter.sh > /dev/null            # on repart de zéro : ancien dîner arrêté, Kafka vidé
mkdir -p logs
mvn -B -q package -DskipTests
docker compose up -d --wait kafka zookeeper

java -jar service-moniteur/target/service-moniteur.jar > logs/moniteur.log 2>&1 &
echo $! >> .pids
if [ "$MODE" = NAIF ] || [ "$MODE" = PAIRE ]; then
  java -jar service-superviseur/target/service-superviseur.jar \
    --superviseur.verrou=$VERROU --superviseur.fenetre-ms=5 > logs/superviseur.log 2>&1 &
  echo $! >> .pids
  until curl -sf localhost:8090/actuator/health > /dev/null; do sleep 1; done
fi
for i in 0 1 2 3 4; do
  java -jar service-philosophe/target/service-philosophe.jar \
    --philo.id=$i --server.port=$((8100 + i)) --philo.mode=$MODE > logs/philosophe-$i.log 2>&1 &
  echo $! >> .pids
done

echo "Partie $1 lancée (mode $MODE)"
echo "Tableau de bord : http://localhost:8080"
echo "Journaux        : logs/"
echo "Arrêt           : ./arreter.sh"
