#!/bin/bash
# Copies ROMs, box art and games.json to the TV box. Safe to re-run (only changed files are re-sent).
# Usage: bash ~/onnGame/push-games.sh [IP:PORT]
TV="${1:-192.168.1.71:5555}"
D="$HOME/onnGame"
APP=/sdcard/Android/data/com.dustin.gamebox/files
{
  adb connect "$TV"
  A="adb -s $TV shell"
  # Game Box must have been started once (install-gamebox.sh does that) so it owns its folders.
  $A "test -d $APP/art" || { echo "Game Box has not created its folders yet: run install-gamebox.sh first"; exit 1; }
  for s in nes snes md pce neogeo cps2; do
    $A mkdir -p /sdcard/ROMs/$s
    echo "== $s"
    adb -s "$TV" push --sync "$D/ROM/$s/." /sdcard/ROMs/$s/ 2>&1 | tail -1
  done
  echo "== Neo Geo BIOS (FinalBurn Neo looks next to the game)"
  adb -s "$TV" push --sync "$D/ROM/bios/neogeo.zip" "$D/ROM/bios/aes.zip" /sdcard/ROMs/neogeo/ 2>&1 | tail -1
  echo "== box art"
  adb -s "$TV" push --sync "$D/art/." $APP/art/ 2>&1 | tail -1
  adb -s "$TV" push "$D/games.json" $APP/games.json 2>&1 | tail -1
  $A du -sh /sdcard/ROMs | tail -1
  $A df -h /sdcard | tail -1
  echo DONE
} 2>&1 | tee "$HOME/onnGame/push-games.txt"
