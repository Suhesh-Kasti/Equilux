#!/usr/bin/env bash
# Wireless adb helper.
#   scripts/adb-wireless.sh pair <ip:pairport> <code>   (phone: Wireless debugging > Pair device with pairing code)
#   scripts/adb-wireless.sh connect <ip:port>           (port from the main Wireless debugging screen)
#   scripts/adb-wireless.sh status
set -euo pipefail
cmd="${1:-status}"
case "$cmd" in
  pair)
    : "${2:?usage: adb-wireless.sh pair <ip:pairport> <code>}"
    : "${3:?usage: adb-wireless.sh pair <ip:pairport> <code>}"
    adb pair "$2" "$3"
    ;;
  connect)
    : "${2:?usage: adb-wireless.sh connect <ip:port>}"
    adb connect "$2"
    adb devices -l
    ;;
  status)
    adb devices -l
    adb shell getprop ro.product.model 2>/dev/null || echo "No device reachable. Ask the human for the current IP:PORT."
    ;;
  *)
    echo "usage: adb-wireless.sh pair|connect|status" >&2
    exit 1
    ;;
esac
