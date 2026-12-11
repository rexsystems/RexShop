---
title: Placeholders
description: PlaceholderAPI tokens.
sidebar:
  order: 3
---

PlaceholderAPI has to be installed when RexShop enables. Restart after adding it. Replace `<item>` with an item id from `shop.yml`, like `diamond`.

| Placeholder | Description |
|---|---|
| `%rexshop_buy_<item>%` | Current price to buy one, formatted, or `-` |
| `%rexshop_sell_<item>%` | Current price paid for one, formatted, or `-` |
| `%rexshop_buy_raw_<item>%` | Buy price as a plain number |
| `%rexshop_sell_raw_<item>%` | Sell price as a plain number |
| `%rexshop_buy_stack_<item>%` | Price to buy a full stack. `buy_stack_raw_` for a plain number |
| `%rexshop_sell_stack_<item>%` | Paid for a full stack. `sell_stack_raw_` for a plain number |
| `%rexshop_base_buy_<item>%` | Base buy price from `shop.yml` |
| `%rexshop_base_sell_<item>%` | Base sell price from `shop.yml` |
| `%rexshop_multiplier_<item>%` | Current price multiplier, like `1.12` |
| `%rexshop_change_<item>%` | Percent from base, like `12` or `-8` |
| `%rexshop_trend_<item>%` | The trend text from the config |
| `%rexshop_name_<item>%` | The item's name |
| `%rexshop_categories%` | Number of categories |
| `%rexshop_items%` | Number of items |
