#!/usr/bin/env bash
# Arrête ce que lancer.sh a démarré : les services Java, puis Kafka et ZooKeeper (avec leurs données).
cd "$(dirname "$0")"
if [ -f .pids ]; then
  xargs kill < .pids 2> /dev/null
  rm -f .pids
fi
docker compose down -v 2> /dev/null
echo "Dîner arrêté"
