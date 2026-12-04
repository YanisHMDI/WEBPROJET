#!/usr/bin/env bash
# Philosophes distribués avec Kafka : 5 philosophes, PAS de superviseur.
# Prérequis : Kafka lancé (docker compose up -d dans le dossier code/).
# Usage : ./lancer-distribue.sh [NOMBRE_DE_REPAS]
set -euo pipefail
cd "$(dirname "$0")"
REPAS="${1:-3}"
PARTIE="partie-$(date +%s)"

echo "› construction"
(cd distribue && mvn -B -q package -DskipTests)

echo "› 5 philosophes, $REPAS repas chacun, aucun superviseur ($PARTIE)"
PIDS=()
for i in 0 1 2 3 4; do
  java -jar distribue/target/philo-kafka-distribue.jar --philo.id=$i --philo.repas="$REPAS" --philo.partie="$PARTIE" &
  PIDS+=($!)
done
wait "${PIDS[@]}"
