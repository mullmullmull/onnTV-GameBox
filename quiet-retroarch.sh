#!/bin/bash
# Turns off RetroArch's start-up banner and the "controller configured" / "remap loaded" pop-ups.
# Usage: bash ~/onnGame/quiet-retroarch.sh [IP:PORT]   (safe to re-run)
TV="${1:-192.168.1.71:5555}"
RA=com.retroarch.ra32
CFG=/sdcard/Android/data/$RA/files/retroarch.cfg
T="$(mktemp -d)"
{
  adb connect "$TV" >/dev/null 2>&1
  adb -s "$TV" shell am force-stop $RA; sleep 1
  adb -s "$TV" pull "$CFG" "$T/retroarch.cfg" >/dev/null || { echo "could not read retroarch.cfg"; exit 1; }
  for k in menu_show_load_content_animation notification_show_autoconfig notification_show_remap_load \
           notification_show_config_override_load notification_show_set_initial_disk notification_show_refresh_rate \
           notification_show_cheats_applied notification_show_patch_applied notification_show_save_state; do
    grep -v "^$k = " "$T/retroarch.cfg" > "$T/c.tmp"; echo "$k = \"false\"" >> "$T/c.tmp"; mv "$T/c.tmp" "$T/retroarch.cfg"
  done
  adb -s "$TV" push "$T/retroarch.cfg" "$CFG" | tail -1
  adb -s "$TV" shell "grep -E 'show_load_content|notification_show' $CFG"
  echo DONE
} 2>&1 | tee "$HOME/onnGame/quiet-retroarch.txt"
