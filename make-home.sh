#!/bin/bash
# Makes Game Box the box's home screen. Undo with: bash ~/onnGame/make-home.sh undo
TV="${2:-192.168.1.71:5555}"
adb connect "$TV" >/dev/null 2>&1
A="adb -s $TV shell"
if [ "$1" = "undo" ]; then
  $A cmd package set-home-activity com.wolf.google.lm/.launcher.LMUHandler
else
  $A cmd package set-home-activity com.dustin.gamebox/.MainActivity
fi
$A input keyevent KEYCODE_HOME
sleep 2
$A cmd package resolve-activity --brief -a android.intent.action.MAIN -c android.intent.category.HOME | tr -d '\r' | tail -1
