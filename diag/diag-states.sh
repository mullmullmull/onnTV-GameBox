#!/bin/bash
# Checks why save-state / resume isn't working.
TV="${1:-192.168.1.71:5555}"
adb connect "$TV" >/dev/null 2>&1
A="adb -s $TV shell"; RA=com.retroarch.ra32
{
  echo "--- Game Box version installed (versionCode should be 2) and storage permission:"
  $A dumpsys package com.dustin.gamebox | tr -d '\r' | grep -E "versionCode|targetSdk|READ_EXTERNAL|WRITE_EXTERNAL|MANAGE_EXTERNAL" | head -8
  echo "--- state files on the box:"
  $A ls -la /sdcard/GameBox/states 2>&1 | tr -d '\r' | head -20
  echo "--- any .state files anywhere RetroArch writes:"
  $A "find /sdcard/RetroArch /sdcard/GameBox /sdcard/Android/data/$RA -name '*.state*' 2>/dev/null | head -10" | tr -d '\r'
  echo "--- RetroArch settings:"
  $A "grep -E 'savestate|rewind_gran|config_save_on_exit' /sdcard/Android/data/$RA/files/retroarch.cfg" | tr -d '\r'
  echo DONE
} 2>&1 | tee "$HOME/onnGame/diag-states.txt"
