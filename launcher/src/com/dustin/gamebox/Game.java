package com.dustin.gamebox;

/** One playable title, as listed in games.json. */
final class Game {
    final String title, system, file, core, art;

    Game(String title, String system, String file, String core, String art) {
        this.title = title;
        this.system = system;
        this.file = file;
        this.core = core;
        this.art = art;
    }

    static String systemName(String key) {
        switch (key) {
            case "nes": return "NES";
            case "snes": return "SNES";
            case "md": return "Genesis";
            case "pce": return "TurboGrafx-16";
            case "neogeo": return "Neo Geo";
            case "cps2": return "CPS-2 Arcade";
            default: return key;
        }
    }
}
