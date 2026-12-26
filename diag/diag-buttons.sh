#!/bin/bash
# Shows how the box maps the Switch Pro Controller's buttons, then listens while you press them.
TV="${1:-192.168.1.71:5555}"
adb connect "$TV" >/dev/null 2>&1
{
  echo "--- the box's key layout for the Pro Controller:"
  adb -s "$TV" shell cat /system/usr/keylayout/Vendor_057e_Product_2009.kl | tr -d '\r' | grep -vE "^#|^$"
  echo
  echo "--- GO: press Minus, Plus, Home, Capture (once each, a second apart). Listening for 20 seconds..."
  adb -s "$TV" shell "timeout 20 getevent -l" | tr -d '\r' | grep -E "EV_KEY" 
  echo DONE
} 2>&1 | tee "$HOME/onnGame/diag-buttons.txt"
