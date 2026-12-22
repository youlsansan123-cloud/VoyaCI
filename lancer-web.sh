#!/usr/bin/env bash
set -e
cd "$(dirname "$0")"
java -cp "classes:lib/*" ci.esatic.agence.serveur.PasserelleHttp 8080 &
API_PID=$!
trap "kill $API_PID 2>/dev/null || true" EXIT
sleep 2
cd web
npm run dev
