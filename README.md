# CommandScoreboard

A gold-themed Paper scoreboard plugin for Command SMP.

## Features
- Gold and dark-themed sidebar layout.
- Money display through Vault and an economy provider.
- Kills and deaths from Minecraft player statistics.
- Total playtime from Minecraft's playtime statistic.
- Keyall countdown with configurable console command at zero.
- Configurable title, lines, refresh interval, and currency formatting.
- Bundled `config.yml`; reload with `/commandscoreboard reload`.

## Requirements
- Paper 26.3 (Java 25).
- Vault and a Vault-compatible economy plugin for the money line.
- FrozeCrates if using the default keyall command.

## Build
Run `mvn clean package`. The JAR is written to `target/command-scoreboard-1.0.0.jar`.
