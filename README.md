# HeartKills

A Paper plugin for Minecraft 26.4+ (Java 25).

- Every player kill gives the killer +1 heart (configurable).
- The player who gets killed loses a heart (configurable, never below 1 heart).
- Max hearts is 20 (configurable).
- If the killer is already at max hearts, the killed player drops a **Heart** item.
- Heart items stack. Eat one (hold right-click, like normal food) to gain a heart.
  Eating is blocked, and the item is kept, if you are already at max hearts.

## Commands (permission `heartkills.admin`)
- `/hearts give <player> [amount]`
- `/hearts set <player> <hearts>`
- `/hearts get <player>`
- `/hearts reload`

## Build
```
mvn clean package
```
The jar ends up in `target/`. GitHub Actions builds it on every push (see the Actions tab -> Artifacts).
