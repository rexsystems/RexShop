---
title: Settings
description: The options in config.yml.
sidebar:
  order: 1
---

## settings

| Key | Default | What it does |
|---|---|---|
| `enabled` | `true` | Turns the whole shop off when `false` |
| `number-format` | `full` | `full` shows 1,500. `short` shows 1.5K |
| `currency-format` | `${amount}` | How money looks. `{amount}` is the number |
| `max-per-transaction` | `2304` | Most items in one trade |

## selling

| Key | Default | What it does |
|---|---|---|
| `only-plain-items` | `true` | Only items that match a fresh item are sold. Renamed, enchanted, damaged, or filled items are skipped |
| `sell-all-details` | `true` | `/sell all` lists each item it sold |

## dynamic-pricing

See [Dynamic prices](/rexshop/guides/dynamic-prices/).

## logging

| Key | Default | What it does |
|---|---|---|
| `enabled` | `true` | Writes every trade to `logs/<date>.log` |
| `console` | `false` | Also prints every trade in the console |

A log line looks like this:

```
2026-12-11 21:40:03 | BUY | Steve (uuid) | diamond x3 | 1503.00
```

## menus

`menus.main`, `menus.category`, and `menus.quantity` set titles, sizes, filler glass, buttons, and the price lines added to each item's lore. Category buttons use `column` (0 to 8) in the last row, because each category picks its own row count.

Lore and button tokens: `{item}`, `{buy}`, `{sell}`, `{buy_stack}`, `{sell_stack}`, `{base_buy}`, `{base_sell}`, `{stack}`, `{trend}`. The amount picker adds `{amount}`, `{total}`, `{have}`, and `{max}`.

The amount buttons are a list. Add, move, or remove entries:

```yaml
amounts:
  - {slot: 10, change: -64, material: RED_STAINED_GLASS_PANE, name: "<red>-64"}
  - {slot: 16, change: 64, material: LIME_STAINED_GLASS_PANE, name: "<green>+64"}
```

## sounds

`buy`, `sell`, `click`, and `error`, each with `enabled`, `sound` (a vanilla key like `entity.player.levelup`), `volume`, and `pitch`.

## messages

Every message can be changed. `<prefix>` inserts `messages.prefix`. An empty message is not sent.
