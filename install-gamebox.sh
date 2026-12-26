#!/bin/bash
# Installs Game Box on the TV box, lets RetroArch read /sdcard/ROMs, and starts Game Box once
# (so it creates its own data folders). Usage: bash ~/onnGame/install-gamebox.sh [IP:PORT]
TV="${1:-192.168.1.71:5555}"
{
  adb connect "$TV"
  A="adb -s $TV shell"
  adb -s "$TV" install -r "$HOME/onnGame/apks/gamebox.apk"
  $A appops set com.retroarch.ra32 MANAGE_EXTERNAL_STORAGE allow
  $A pm grant com.retroarch.ra32 android.permission.READ_EXTERNAL_STORAGE 2>&1 | tail -1
  $A pm grant com.retroarch.ra32 android.permission.WRITE_EXTERNAL_STORAGE 2>&1 | tail -1
  $A appops get com.retroarch.ra32 MANAGE_EXTERNAL_STORAGE
  $A pm grant com.dustin.gamebox android.permission.READ_EXTERNAL_STORAGE 2>&1 | tail -1
  $A pm grant com.dustin.gamebox android.permission.WRITE_EXTERNAL_STORAGE 2>&1 | tail -1
  $A am start -n com.dustin.gamebox/.MainActivity
  sleep 3
  $A ls -la /sdcard/Android/data/com.dustin.gamebox/files
  $A df -h /sdcard | tail -1
  echo DONE
} 2>&1 | tee "$HOME/onnGame/install-gamebox.txt"
