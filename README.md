# onnTV-GameBox

A simple frontend for launching retro games on an Onn 4K Plus (Android TV) box.
**Game Box** boots straight into a grid of box art; pick a game and it opens in RetroArch with the right core.
Built with no Gradle (aapt2 + javac + d8) the same way as [onnTV-Frontend](https://github.com/mullmullmull/onnTV-Frontend).

Library: NES, SNES, Genesis, TurboGrafx-16, Neo Geo and CPS-2 (254 games). ROMs, BIOS files and box art are **not** in this repo.

## What's here
| Path | What it is |
|---|---|
| `launcher/` | Game Box app (package `com.dustin.gamebox`): grid, system tabs, Resume / Start fresh prompt, settings cog |
| `games.json` | The game list: title, system, ROM file, RetroArch core, art file |
| `autoconfig/Pro Controller.cfg` | Custom RetroArch profile for a Switch Pro Controller (Capture = quit to Game Box, L2 rewind, R2 fast-forward) |
| `build-launcher.sh` | Builds `apks/gamebox.apk` on the Mac |
| `install-gamebox.sh` | Installs it, gives RetroArch/Game Box storage access, starts it once |
| `push-games.sh` | Copies ROMs, BIOS, box art and `games.json` to the box |
| `set-controls.sh`, `apply-autoconfig.sh` | Button swap (A/B, X/Y), quit/menu hotkeys, rewind/fast-forward |
| `set-states.sh` | Auto-save on quit / auto-load, 2x rewind |
| `quiet-retroarch.sh` | Turns off RetroArch's start-up banner and pop-ups |
| `make-home.sh` | Makes Game Box the home screen (`undo` restores Launcher Manager) |
| `diag/` | Troubleshooting scripts (launch logs, controller/button info, save-state check) |
| `art-tools/` | Scripts used to match box art from the libretro-thumbnails repos |

## Folder layout expected on the Mac (`~/onnGame`)
```
ROM/{nes,snes,md,pce,neogeo,cps2}/   game files
ROM/bios/neogeo.zip, aes.zip         Neo Geo BIOS (copied next to the Neo Geo games)
art/                                 box art JPEGs named in games.json
```

## Setup order
1. Install RetroArch (32-bit build, `com.retroarch.ra32`) and download these cores in its Online Updater:
   Snes9x, Genesis Plus GX, FCEUmm, Beetle PCE Fast, FinalBurn Neo, FB Alpha 2012 CPS-2.
2. `bash build-launcher.sh`, then `bash install-gamebox.sh`
3. `bash push-games.sh`
4. `bash set-controls.sh`, `bash apply-autoconfig.sh`, `bash set-states.sh`, `bash quiet-retroarch.sh`
5. `bash make-home.sh` (reboot once to check it comes up in Game Box)

All scripts default to the box at `192.168.1.71:5555`; pass `IP:PORT` as the first argument to change it.

## Notes and gotchas
- The box is 32-bit userspace only, so use the `ra32` RetroArch build and `*_libretro_android.so` armv7 cores.
- Game Box creates its own data folder on first start; folders made over adb are not readable by the app. Run `install-gamebox.sh` before `push-games.sh`.
- ROM sets must match the core version. CPS-2 sets here are older sets, so they use the FB Alpha 2012 CPS-2 core; Neo Geo sets must match current FinalBurn Neo (older sets fail with "missing files").
- The Neo Geo BIOS is read from next to the game, so `push-games.sh` copies `neogeo.zip` and `aes.zip` into `/sdcard/ROMs/neogeo`.
- Controller profile is for a Switch Pro Controller only (vendor 057e / product 2009). Other controllers need their own file in `autoconfig/`.
- Resume prompt: RetroArch auto-saves `<rom name>.state.auto` to `/sdcard/GameBox/states`; Game Box asks Resume / Start fresh if one exists.
