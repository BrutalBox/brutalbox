======================================================================
INSTALACJA — BRUTALBOX (TAB + PLUGIN /ULEPSZ) — MINECRAFT 26.4
======================================================================

1. WYMAGANIA SERWERA:
   - Silnik: PaperMC / Purpur 26.4
   - Java: JDK 25 (wymagane dla Paper 26.x)
   - Pluginy do TAB: TAB (NEZNAMY), PlaceholderAPI, LuckPerms
   - Pluginy opcjonalne do /ulepsz: Vault + plugin od ekonomii (np. EssentialsX)

2. KOMPILACJA PLUGINU /ULEPSZ (BrutalUlepsz.jar):
   a) Rozpakuj folder z projektem Maven.
   b) Upewnij się, że masz zainstalowane Java 25 oraz Maven.
   c) W terminalu wpisz: mvn clean package
   d) Gotowy plik .jar znajdziesz w folderze target/brutalulepsz-1.0.0.jar
   e) Wrzuć plik .jar do folderu /plugins/ na serwerze i zrestartuj serwer.

3. KONFIGURACJA TAB (IP: BrutalBox):
   a) Wrzuć pliki config.yml, groups.yml oraz animations.yml do /plugins/TAB/
   b) Wpisz w konsoli: /tab reload
   c) Pobierz dodatki PlaceholderAPI (w konsoli):
      papi ecloud download Player
      papi ecloud download Statistic
      papi ecloud download Vault
      papi ecloud download LuckPerms
      papi reload

4. KOMENDY ADMINA /ULEPSZ:
   - /ulepsz               (otwiera menu ulepszania ekwipunku)
   - /ulepsz reload        (przeładowuje config.yml)
   - /ulepsz giveodlamek <gracz> <ilość>  (nadaje Odłamki Lodu)
