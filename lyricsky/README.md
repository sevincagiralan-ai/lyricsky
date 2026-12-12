# LyricSky (Fabric 1.21.1)

Zeigt die Woerter deines aktuellen Spotify-Songs gross im Bild an, Wort fuer Wort im Takt.

## Bauen
1. Java 21 installieren.
2. Den Gradle-Wrapper aus dem offiziellen Fabric-Example-Mod (github.com/FabricMC/fabric-example-mod)
   in diesen Ordner kopieren (gradlew, gradlew.bat, Ordner gradle/) ODER Gradle 8.8+ installieren
   und `gradle wrapper` ausfuehren.
3. `./gradlew build`  ->  fertige Mod in build/libs/lyricsky-1.0.0.jar
4. Jar in den mods-Ordner legen (zusammen mit Fabric API fuer 1.21.1).

## Spotify einrichten (einmalig)
1. https://developer.spotify.com/dashboard -> Create app
2. Redirect URI eintragen: http://127.0.0.1:8888/callback
3. API: "Web API" ankreuzen, speichern, Client ID kopieren.
4. In Minecraft:
   /lyricsky clientid DEINE_CLIENT_ID
   /lyricsky login      (Browser oeffnet sich, zustimmen)
5. Song in Spotify abspielen. Fertig.

## Befehle
/lyricsky toggle | scale <0.5-8> | y <0-90> | offset <ms> | logout
Wenn die Woerter zu frueh/spaet kommen: /lyricsky offset 300 (oder -300).

Lyrics kommen live von lrclib.net und werden nicht in der Mod gespeichert.
