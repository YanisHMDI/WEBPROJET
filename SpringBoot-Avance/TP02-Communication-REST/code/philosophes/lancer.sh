#!/usr/bin/env bash
# Lance le superviseur puis 5 philosophes (un micro-service chacun) et affiche leurs consoles.
# Usage : ./lancer.sh [NOMBRE_DE_REPAS]
set -euo pipefail
cd "$(dirname "$0")"
REPAS="${1:-3}"
mkdir -p logs

echo "› construction"
(cd superviseur && mvn -B -q package -DskipTests) && (cd philosophe && mvn -B -q package -DskipTests)

echo "› superviseur sur le port 8090"
java -jar superviseur/target/philo-superviseur.jar > logs/superviseur.log 2>&1 &
SUP=$!
trap 'kill $SUP 2>/dev/null' EXIT
until curl -sf localhost:8090/api/etat >/dev/null; do sleep 0.5; done

echo "› 5 philosophes, $REPAS repas chacun"
for i in 0 1 2 3 4; do
  java -jar philosophe/target/philo-philosophe.jar --philo.id=$i --philo.repas="$REPAS" &
done
wait $(jobs -p | grep -v "^$SUP$")

echo
echo "› console du superviseur"
grep SuperviseurController logs/superviseur.log | sed "s/.*SuperviseurController *: //"
