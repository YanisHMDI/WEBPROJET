#!/usr/bin/env bash
# Philosophes centralisés avec Kafka : 1 superviseur + 5 philosophes, aucun appel REST.
# Prérequis : Kafka lancé (docker compose up -d dans le dossier code/).
# Usage : ./lancer.sh [NOMBRE_DE_REPAS]
set -euo pipefail
cd "$(dirname "$0")"
REPAS="${1:-3}"
mkdir -p logs

echo "› construction"
(cd superviseur && mvn -B -q package -DskipTests) && (cd philosophe && mvn -B -q package -DskipTests)

echo "› superviseur"
java -jar superviseur/target/philo-kafka-superviseur.jar > logs/superviseur.log 2>&1 &
SUP=$!
trap 'kill $SUP 2>/dev/null' EXIT
sleep 8

echo "› 5 philosophes, $REPAS repas chacun"
PIDS=()
for i in 0 1 2 3 4; do
  java -jar philosophe/target/philo-kafka-philosophe.jar --philo.id=$i --philo.repas="$REPAS" &
  PIDS+=($!)
done
wait "${PIDS[@]}"
sleep 2

echo
echo "› console du superviseur"
grep -E "servi|terminé|Ordre" logs/superviseur.log
