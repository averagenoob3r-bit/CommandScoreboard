# Lunar Custom Plugin

This is a separate Paper plugin project stored in the CommandScoreboard repository. It produces its own JAR; it is not merged into the CommandScoreboard plugin main class.

## Requirements
- Paper 26.3 build 218 or compatible
- Java 25

## Build
Run \`mvn -f lunar-custom-plugin/pom.xml clean package\`. Output: \`lunar-custom-plugin/target/lunar-custom-plugin-1.0.0.jar\`.

## Commands
- \`/skipgrace\` — opens a confirmation menu and ends the player's current grace period.
- \`/withdraw live\` — removes one life and gives a physical Live item.
- \`/revive\` — select an online ghost, review the 0 → 1 life transaction, and consume one Live item to revive them.

## Crafting
\`D T D\` / \`G N G\` / \`D G D\`, where D=Diamond, T=Totem of Undying, G=Gold Ingot, N=Netherite Ingot.

The custom item is a namespaced, enchanted Totem of Undying named Live. Ordinary totems are unaffected.

## Known limitations
The current implementation uses Paper inventory menus for all players; Bedrock-specific forms are not implemented. Its lives sidebar uses the scoreboard sidebar slot and can conflict with CommandScoreboard if both plugins are enabled together. The two plugins currently build as separate JARs.
