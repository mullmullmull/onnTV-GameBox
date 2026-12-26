#!/bin/bash
# Lists the game controllers the TV box sees (name, vendor/product ids, key layout).
TV="${1:-192.168.1.71:5555}"
adb connect "$TV" >/dev/null 2>&1
{
  adb -s "$TV" shell dumpsys input | tr -d '\r' | awk '
    /^ +[0-9-]+: / {blk=$0; show=0; next}
    {buf[NR]=$0}
    /Sources:.*(GAMEPAD|JOYSTICK)/ {show=1}
  ' >/dev/null
  adb -s "$TV" shell dumpsys input | tr -d '\r' | grep -E "^ +[0-9-]+: |Classes|Sources|KeyLayoutFile|Identifier|Vendor|Product|Descriptor|Bus" | grep -B1 -A8 -iE "gamepad|joystick" | grep -vE "^--$" | head -60
  echo DONE
} 2>&1 | tee "$HOME/onnGame/diag-controller.txt"
