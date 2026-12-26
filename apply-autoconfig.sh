#!/bin/bash
# Installs a custom Switch Pro Controller profile: Capture button = quit to Game Box (no RetroArch menu).
# Usage: bash ~/onnGame/apply-autoconfig.sh [IP:PORT]
TV="${1:-192.168.1.71:5555}"
RA=com.retroarch.ra32
CFG=/sdcard/Android/data/$RA/files/retroarch.cfg
T="$(mktemp -d)"
{
  adb connect "$TV" >/dev/null 2>&1
  A="adb -s $TV shell"
  $A am force-stop $RA; sleep 1
  $A mkdir -p /sdcard/GameBox/autoconfig
  adb -s "$TV" push "$HOME/onnGame/autoconfig/Pro Controller.cfg" "/sdcard/GameBox/autoconfig/Pro Controller.cfg" | tail -1
  adb -s "$TV" pull "$CFG" "$T/retroarch.cfg" >/dev/null || { echo "could not read retroarch.cfg"; exit 1; }
  for kv in 'joypad_autoconfig_dir|/storage/emulated/0/GameBox/autoconfig' 'input_autodetect_enable|true' 'input_exit_emulator_btn|nul' 'input_menu_toggle_btn|nul'; do
    k="${kv%%|*}"; v="${kv#*|}"
    grep -v "^$k = " "$T/retroarch.cfg" > "$T/c.tmp"; echo "$k = \"$v\"" >> "$T/c.tmp"; mv "$T/c.tmp" "$T/retroarch.cfg"
  done
  adb -s "$TV" push "$T/retroarch.cfg" "$CFG" | tail -1
  adb -s "$TV" shell "grep -E 'joypad_autoconfig_dir|input_exit|input_menu_toggle|input_autodetect' $CFG"
  echo DONE
} 2>&1 | tee "$HOME/onnGame/apply-autoconfig.txt"
