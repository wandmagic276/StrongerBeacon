# StrongerBeacon 1.0.2

Minecraft 26.4.1 · NeoForge 26.4.1.7-beta · Java 25 · MIT License

**Download:** [strongerbeacon-neoforge-26.4.1-1.0.2.jar](https://github.com/wandmagic276/StrongerBeacon/releases/download/v1.0.2/strongerbeacon-neoforge-26.4.1-1.0.2.jar)

## What's new in 1.0.2

- **AnvilCraft compatibility fixed.** With AnvilCraft installed, a full cursed-gold base and a cursed-gold ingot now convert the beacon into a Corrupted Beacon again when confirming through StrongerBeacon's custom UI.
- The confirmation path now runs through vanilla `BeaconMenu.updateEffects(...)`, so AnvilCraft's payment-slot hook is reached.
- Existing StrongerBeacon pages, effect combinations, right-column modes, flight, and True Strength mechanics are preserved.
- Verified with AnvilCraft `1.6.1+build.3286`: **199 logic checks** and **60 UI checks** passed, including the end-to-end cursed-gold conversion test through the custom beacon screen.

## Features

- Beacons up to level 8, with a maximum range of 178 blocks.
- Mixed-material pyramids: each complete layer takes the lowest tier present:
  - Emerald Block: +0.25 level
  - Diamond Block: +0.5 level
  - Netherite Block: +1 level
  - Iron Block, Gold Block, or other valid vanilla base blocks: +0
- A second beacon page with Luck, Saturation, Hero of the Village, Flight, True Strength, and Amplifier III.
- Flight unlocked at level 7:
  - Flight I: creative-style flight in Survival/Adventure
  - Flight II: 1.5× speed
  - Flight III: 2.0× speed at level 8
- True Strength at level 8:
  - Level I: ×2.3 damage
  - Level II: ×3.6 damage
  - Level III: ×4.9 damage
  - Vanilla Strength's flat damage bonus is applied first; True Strength multiplies the result.

## Requirements

- Minecraft 26.4.1
- NeoForge 26.4.1.7-beta
- Java 25
- No extra mod dependencies; AnvilCraft is optional

## Links

- [Repository](https://github.com/wandmagic276/StrongerBeacon)
- [Previous release 1.0.1](https://github.com/wandmagic276/StrongerBeacon/releases/tag/v1.0.1)
- [Modrinth / CurseForge description — English](https://github.com/wandmagic276/StrongerBeacon/blob/main/PLATFORM_DESCRIPTION.en-US.md)
- [Modrinth / CurseForge description — 简体中文](https://github.com/wandmagic276/StrongerBeacon/blob/main/PLATFORM_DESCRIPTION.zh-CN.md)
