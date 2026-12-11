---
title: RexShop
description: A GUI shop with Vault prices and optional dynamic pricing for Paper, Purpur, and Folia.
---

RexShop is a menu shop. Players pick a category, then an item, then how many to buy or sell. They can also sell from their inventory with `/sell hand` and `/sell all`.

Messages use MiniMessage. Legacy `&` codes, `&#RRGGBB`, and `#RRGGBB` also work.

## Files

```
plugins/RexShop/
  config.yml     settings, menus, sounds, messages
  shop.yml       categories and items
  prices.yml     current price changes (dynamic prices only)
  logs/          one trade log per day
```

A reload that adds missing keys to `config.yml` writes `config.yml.bak.<timestamp>` first. Values you already set stay as they are.

## Next

- [Installation](/rexshop/getting-started/installation/)
- [Categories and items](/rexshop/configuration/shop/)
- [Dynamic prices](/rexshop/guides/dynamic-prices/)
