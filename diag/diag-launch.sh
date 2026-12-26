#!/bin/bash
# Launches one TurboGrafx game and one CPS2 game, capturing RetroArch's log for each.
# Usage: bash ~/onnGame/diag-launch.sh [IP:PORT]
TV="${1:-192.168.1.71:5555}"
adb connect "$TV" >/dev/null 2>&1
A="adb -s $TV shell"
RA=com.retroarch.ra32
try() { # system file core
  echo; echo "################ $1 / $2 / $3"
  $A am force-stop $RA; sleep 1
  adb -s "$TV" logcat -c
  $A "am start -n $RA/com.retroarch.browser.retroactivity.RetroActivityFuture -e ROM '/storage/emulated/0/ROMs/$1/$2' -e LIBRETRO /data/data/$RA/cores/$3_libretro_android.so -e CONFIGFILE /storage/emulated/0/Android/data/$RA/files/retroarch.cfg" >/dev/null
  sleep 14
  adb -s "$TV" logcat -d | tr -d '\r' | grep -E "RetroArch|libretro|\[ERROR\]|\[WARN\]|\[INFO\]|dlopen|FATAL|AndroidRuntime|signal [0-9]+|Fatal signal|DEBUG" | grep -vE "PlayerBase|cast_core|gralloc" | tail -45
}
{
  echo "--- files in RetroArch's data folders:"
  $A ls /sdcard/Android/data/$RA/files 2>&1 | tr -d '\r' | head -30
  echo "--- cores in RetroArch's own folder (may be blocked):"
  $A run-as $RA ls cores 2>&1 | head
  try pce "Blazing Lazers (USA).pce" mednafen_pce
  try pce "Blazing Lazers (USA).pce" mednafen_pce_fast
  try cps2 sfa2.zip fbneo
  $A am force-stop $RA
  $A input keyevent KEYCODE_HOME
  echo DONE
} 2>&1 | tee "$HOME/onnGame/diag-launch.txt"
