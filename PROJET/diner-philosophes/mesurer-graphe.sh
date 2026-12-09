#!/usr/bin/env bash
# Partie 5.7 : temps de calcul selon le nombre d'ouvriers et la taille du graphe.
# À lancer pendant qu'un dîner tourne (./lancer.sh 1 par exemple) : P0 (port 8100) joue le maître,
# les quatre autres philosophes sont ses ouvriers.
set -euo pipefail
MAITRE=localhost:8100

mesurer() {   # calcul noeuds arcs ouvriers
  curl -sf -X POST "$MAITRE/maitre/$1?noeuds=$2&arcs=$3&ouvriers=$4" |
    jq -r --arg calcul "$1" '[$calcul, .noeuds, .arcs, .ouvriers, .tempsDistribueMs, .tempsSequentielMs, .relances, .correct] | @tsv'
}

mesurer degres 100000 500000 4 > /dev/null          # échauffement de la JVM
printf "calcul\tnoeuds\tarcs\touvriers\tdistribue_ms\tsequentiel_ms\trelances\tcorrect\n"
for noeuds in 100000 1000000; do
  for ouvriers in 1 2 4; do
    mesurer degres $noeuds $((noeuds * 5)) $ouvriers
  done
done
for ouvriers in 1 2 4; do
  mesurer accessibilite 1000000 2000000 $ouvriers
done
