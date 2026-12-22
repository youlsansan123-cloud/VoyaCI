#!/bin/sh
for a in PLT COC YAM; do
  java -cp "classes:lib/*" ci.esatic.agence.serveur.ServeurAgence $a --gui &
done
wait
