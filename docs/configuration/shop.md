---
title: Categories and items
description: Setting up shop.yml.
sidebar:
  order: 2
---

```yaml
categories:
  ores:
    name: "<aqua>Ores & Minerals"
    icon: DIAMOND
    slot: 12
    rows: 3
    title: "<dark_gray>Shop » Ores <gray>({page}/{pages})"
    permission: ""
    lore:
      - "<gray>Sell what you mine"
    items:
      iron_ingot: {buy: 25, sell: 5}
      diamond:
        buy: 500
        sell: 100
        dynamic: {percent-per-item: 0.2, min-multiplier: 0.4}
      netherite_scrap:
        buy: 2500
        sell: 400
        dynamic: false
```

## Categories

| Key | What it does |
|---|---|
| `name` | Name on the icon in the main menu |
| `icon` | Material of the icon |
| `slot` | Slot in the main menu. Left out, the next free slot is used |
| `rows` | 2 to 6. The last row holds the buttons. Extra items go on more pages |
| `title` | Menu title. `{category}`, `{page}`, `{pages}` |
| `permission` | Empty for everyone, or a permission node players need |
| `lore` | Lines on the icon |

## Items

The key is the item id. It is used in placeholders and commands, so it must be unique across all categories. Ids use lowercase `a-z`, `0-9`, `_`, and `-`.

| Key | What it does |
|---|---|
| `material` | Defaults to the item id |
| `buy` | Price for one. `0` or left out means it can't be bought |
| `sell` | Paid for one. `0` or left out means it can't be sold |
| `name` | Optional display name |
| `lore` | Optional lines above the prices |
| `permission` | Optional permission to trade it |
| `dynamic` | `false` for a fixed price, or a section that overrides values from `dynamic-pricing` in `config.yml` |

A sell price above the buy price would let players buy and sell back for free money, so RexShop lowers it to the buy price and warns in the console.

## Selling with commands

`/sell hand` and `/sell all` use the first item in `shop.yml` that sells a material. Items in the off hand and armor slots are never sold.
