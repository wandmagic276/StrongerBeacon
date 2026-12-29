# StrongerBeacon 1.0.1

Minecraft 26.4.1 · NeoForge 26.4.1.7-beta · Java 25 · MIT License

**Download:** [strongerbeacon-neoforge-26.4.1-1.0.1.jar](https://github.com/wandmagic276/StrongerBeacon/releases/download/v1.0.1/strongerbeacon-neoforge-26.4.1-1.0.1.jar)

**Push vanilla beacons beyond level 4 — up to level 8 — with mixed-material pyramids, a second page of effects, survival flight, and a new attack boost called True Strength.**

StrongerBeacon keeps the familiar beacon pyramid, payment and UI conventions, then adds mixed-material layers, a second page of effects, real survival flight, and a new attack boost called True Strength. Your beacon works the way you remember — it simply goes further.

## Highlights

- **Beacons up to level 8**, with a maximum range of **178 blocks**.
- **Mixed-material pyramids**: each layer takes the lowest tier present.
- **A second beacon page** with Luck, Saturation, Hero of the Village, Flight and True Strength.
- **Survival and Adventure flight** at level 7.
- **True Strength**, a new level-8 primary effect.
- **No extra mod dependencies**; existing worlds and beacons can be used right away.

## Pyramid levels

Vanilla levels 1–4 still work exactly as before. Above that, each complete 3×3, 5×5, 7×7 or 9×9 layer grants a bonus based on the lowest-tier material in that layer:

| Lowest block in the layer | Bonus |
| --- | ---: |
| Emerald Block | +0.25 level |
| Diamond Block | +0.5 level |
| Netherite Block | +1 level |
| Iron Block, Gold Block or any other valid vanilla base block | +0 |

Examples:

- A layer containing iron, emerald and diamond blocks gets **+0**, because iron is the lowest tier.
- A layer containing only diamond and netherite blocks gets **+0.5**, because diamond is the lowest tier.
- A layer containing only diamond and emerald blocks gets **+0.25**.
- All four layers must be entirely netherite to reach **level 8**.

Each extra level adds 32 blocks of beacon range, including quarter levels. A level-4 beacon reaches 50 blocks, an emerald pyramid reaches level 5 / 82 blocks, a diamond pyramid reaches level 6 / 114 blocks, and a full netherite pyramid reaches level 8 / 178 blocks.

## New beacon effects

The second page adds new primary effects in the same centered button style as vanilla:

| Unlock level | Effect |
| ---: | --- |
| 5 | Luck |
| 6 | Saturation (secondary) |
| 7 | Hero of the Village, Flight |
| 8 | True Strength, Amplifier III (secondary) |

Page one still offers Speed, Haste, Resistance, Jump Boost, Strength, Regeneration and Amplifier II. You can choose one primary effect and one option from the right column: Regeneration, Saturation, or Amplifier II/III. Amplifiers raise the selected primary effect, while Regeneration and Saturation work as independent level-I effects. Changing the primary effect clears any selected II/III amplifier, but keeps Regeneration or Saturation. Paging or cancelling costs nothing and sends nothing; only confirming applies the selection and consumes one valid payment item.

## Flight

Flight unlocks at **beacon level 7**. In Survival or Adventure, the effect lets you double-tap Space to toggle creative-style flight, hover, ascend and descend, while walking normally when landed. You take no fall damage while the effect is active, and flight stops automatically when the effect ends.

- Flight I: same speed as creative flight.
- Flight II: 1.5× horizontal and vertical flight speed. At level 7, pair Flight with Amplifier II.
- Flight III: 2.0× speed, requiring a level-8 beacon with Amplifier III.

## True Strength

True Strength is the level-8 primary effect, using the classic Java Edition 1.7 Strength sprite. It does not replace vanilla Strength, and both can be active at once.

With True Strength level `t` and damage before it is applied equal to `x`, the final damage is:

`(1 + 1.3 × t) × x`

| Tier | Damage multiplier |
| --- | ---: |
| I | ×2.3 |
| II | ×3.6 |
| III | ×4.9 |

If you have both vanilla Strength and True Strength, vanilla Strength's flat attack-damage bonus is applied first, then True Strength multiplies the result. For example, with Strength I adding 3 damage, True Strength I gives `(base attack damage + 3) × 2.3`.

## Requirements & compatibility

- Minecraft **26.4.1**, NeoForge **26.4.1.7-beta**, Java **25**.
- Drop the JAR into `mods/`; no extra mod dependencies or configuration are required.
- Works in singleplayer; for multiplayer, install it on both the client and the server.
- Does not replace the vanilla beacon block, block entity type or menu type, so existing beacons in your world keep working.

## Release 1.0.1 notes

- English (`en_us`) UI verified in-game; no Chinese text remains in the English interface and the layout is unchanged.
- `.lang` translation templates are included for the custom effects and UI strings.
- Version bumped to `1.0.1`.

## Links

- [Bilingual README](https://github.com/wandmagic276/StrongerBeacon/blob/main/README.md)
- [Chinese technical documentation](https://github.com/wandmagic276/StrongerBeacon/blob/main/README.zh-CN.md)
- [Modrinth / CurseForge description — English](https://github.com/wandmagic276/StrongerBeacon/blob/main/PLATFORM_DESCRIPTION.en-US.md)
- [Modrinth / CurseForge description — 简体中文](https://github.com/wandmagic276/StrongerBeacon/blob/main/PLATFORM_DESCRIPTION.zh-CN.md)
- [License](https://github.com/wandmagic276/StrongerBeacon/blob/main/LICENSE)
