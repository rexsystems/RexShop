---
title: Commands
description: Every RexShop command.
sidebar:
  order: 1
---

| Command | Permission | What it does |
|---|---|---|
| `/shop` | `rexshop.use` | Opens the main menu |
| `/shop <category>` | `rexshop.use` | Opens one category |
| `/shop price [item]` | `rexshop.use` | Shows an item's prices, or the item in your hand |
| `/sell hand [amount]` | `rexshop.sell.hand` | Sells the item in your hand, all of it or the amount given |
| `/sell all` | `rexshop.sell.all` | Sells everything in your inventory the shop buys |
| `/shop open <player> [category]` | `rexshop.admin` | Opens the shop for a player. Works from the console and NPC plugins |
| `/shop resetprices [item\|all]` | `rexshop.admin` | Puts dynamic prices back to base |
| `/shop reload` | `rexshop.admin` | Reloads `config.yml` and `shop.yml` |

Aliases: `/rexshop`, `/rshop` for `/shop`, and `/rexsell` for `/sell`.

## In the menu

| Click | What it does |
|---|---|
| Left click | Choose an amount to buy |
| Right click | Choose an amount to sell |
| Shift + left click | Buy one stack |
| Shift + right click | Sell all of that item you have |
