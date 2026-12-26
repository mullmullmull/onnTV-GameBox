#!/bin/bash
# Save-state behaviour: RetroArch auto-saves when a game is closed and auto-loads when it starts
# (Game Box asks "Resume / Start fresh" first). Also makes rewind run at 2x speed.
# Usage: bash ~/onnGame/set-states.sh [IP:PORT]   (safe to re-run)
TV="${1:-192.168.1.71:5555}"
RA=com.retroarch.ra32
CFG=/sdcard/Android/data/$RA/files/retroarch.cfg
T="$(mktemp -d)"
{
  adb connect "$TV" >/dev/null 2>&1
  adb -s "$TV" shell am force-stop $RA; sleep 1
  adb -s "$TV" shell mkdir -p /sdcard/GameBox/states
  adb -s "$TV" pull "$CFG" "$T/retroarch.cfg" >/dev/null || { echo "could not read retroarch.cfg"; exit 1; }
  for kv in 'savestate_directory|/storage/emulated/0/GameBox/states' 'savestate_auto_save|true' 'savestate_auto_load|true' \
            'savestate_thumbnail_enable|false' 'sort_savestates_enable|false' 'sort_savestates_by_content_enable|false' 'rewind_granularity|2'; do
    k="${kv%%|*}"; v="${kv#*|}"
    grep -v "^$k = " "$T/retroarch.cfg" > "$T/c.tmp"; echo "$k = \"$v\"" >> "$T/c.tmp"; mv "$T/c.tmp" "$T/retroarch.cfg"
  done
  adb -s "$TV" push "$T/retroarch.cfg" "$CFG" | tail -1
  adb -s "$TV" shell "grep -E 'savestate|rewind_gran' $CFG"
  echo DONE
} 2>&1 | tee "$HOME/onnGame/set-states.txt"
