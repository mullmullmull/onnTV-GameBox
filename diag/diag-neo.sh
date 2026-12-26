#!/bin/bash
# Launches King of Fighters '98 with the MAME 2003 core with RetroArch's detailed logging on.
TV="${1:-192.168.1.71:5555}"
adb connect "$TV" >/dev/null 2>&1
A="adb -s $TV shell"; RA=com.retroarch.ra32
CFG=/sdcard/Android/data/$RA/files/retroarch.cfg
T="$(mktemp -d)"
{
  $A am force-stop $RA; sleep 1
  adb -s "$TV" pull "$CFG" "$T/retroarch.cfg" >/dev/null
  grep -v "^log_verbosity = " "$T/retroarch.cfg" > "$T/c.tmp"; echo 'log_verbosity = "true"' >> "$T/c.tmp"
  adb -s "$TV" push "$T/c.tmp" "$CFG" >/dev/null
  echo "--- system folder RetroArch uses:"; grep -E "^system_directory" "$T/retroarch.cfg"
  adb -s "$TV" logcat -c
  $A "am start -n $RA/com.retroarch.browser.retroactivity.RetroActivityFuture -e ROM /storage/emulated/0/ROMs/neogeo/kof98.zip -e LIBRETRO /data/data/$RA/cores/mame2003_libretro_android.so -e CONFIGFILE $CFG" >/dev/null
  sleep 15
  adb -s "$TV" logcat -d | tr -d '\r' | grep -E "RetroArch|Fatal signal|SIGSEGV|SIGABRT|DEBUG  |AndroidRuntime" | grep -vE "PlayerBase|cast_core|retro_core_option|\[Audio\]|\[Input\]|\[Vulkan\]" | tail -70
  # put normal logging back
  grep -v "^log_verbosity = " "$T/retroarch.cfg" > "$T/c.tmp"; echo 'log_verbosity = "false"' >> "$T/c.tmp"
  $A am force-stop $RA; sleep 1
  adb -s "$TV" push "$T/c.tmp" "$CFG" >/dev/null
  echo DONE
} 2>&1 | tee "$HOME/onnGame/diag-neo.txt"
