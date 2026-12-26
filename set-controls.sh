#!/bin/bash
# Controller setup for Game Box / RetroArch (safe to re-run):
#   - face buttons swapped (A<->B, X<->Y) via per-core remap files
#   - controller Back button quits the game straight to Game Box (no RetroArch menu)
#   - press both stick-clicks (L3+R3) together to open the RetroArch menu
#   - L2 = rewind (hold), R2 = fast-forward (hold)
# Usage: bash ~/onnGame/set-controls.sh [IP:PORT]
TV="${1:-192.168.1.71:5555}"
RA=com.retroarch.ra32
CFG=/sdcard/Android/data/$RA/files/retroarch.cfg
REMAPS=/sdcard/GameBox/remaps
T="$(mktemp -d)"
{
  adb connect "$TV" >/dev/null 2>&1
  A="adb -s $TV shell"
  $A am force-stop $RA; sleep 1
  adb -s "$TV" pull "$CFG" "$T/retroarch.cfg" >/dev/null || { echo "could not read retroarch.cfg"; exit 1; }
  cp "$T/retroarch.cfg" "$HOME/onnGame/retroarch.cfg.backup"
  set_key() { grep -v "^$1 = " "$T/retroarch.cfg" > "$T/c.tmp"; echo "$1 = \"$2\"" >> "$T/c.tmp"; mv "$T/c.tmp" "$T/retroarch.cfg"; }
  set_key input_remapping_directory "$REMAPS"
  set_key input_enable_hotkey_btn nul
  set_key input_exit_emulator_btn 4
  set_key quit_press_twice false
  set_key confirm_quit false
  set_key input_menu_toggle_btn nul
  set_key input_menu_toggle_gamepad_combo 2
  set_key rewind_enable true
  set_key input_rewind_btn 104
  set_key input_hold_fast_forward_btn 105
  adb -s "$TV" push "$T/retroarch.cfg" "$CFG" | tail -1
  # remap files: RetroPad B<->A and Y<->X (0=B 1=Y 8=A 9=X)
  for core in "Snes9x" "Genesis Plus GX" "FCEUmm" "Beetle PCE Fast" "FinalBurn Neo" "FB Alpha 2012 CPS-2" "MAME 2003-Plus" "MAME 2003"; do
    mkdir -p "$T/r/$core"
    printf 'input_player1_btn_b = "8"\ninput_player1_btn_a = "0"\ninput_player1_btn_y = "9"\ninput_player1_btn_x = "1"\n' > "$T/r/$core/$core.rmp"
    $A mkdir -p "$REMAPS/$core"
    adb -s "$TV" push "$T/r/$core/$core.rmp" "$REMAPS/$core/$core.rmp" | tail -1
  done
  echo "--- values now in retroarch.cfg:"
  adb -s "$TV" shell "grep -E 'input_remapping_directory|input_exit_emulator_btn|input_menu_toggle|input_rewind_btn|input_hold_fast|rewind_enable|quit_press|input_enable_hotkey' $CFG"
  echo DONE
} 2>&1 | tee "$HOME/onnGame/set-controls.txt"
