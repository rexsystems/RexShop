<p align="center">
  <img src=".github/icon.png" alt="RexShop logo" width="128">
</p>

# RexShop

A GUI shop for Paper, Purpur, and Folia. Players buy and sell items for Vault money from categories you set up in `shop.yml`, sell straight from their inventory with `/sell hand` and `/sell all`, and prices can move with supply and demand.

<p>
  <img src="https://img.shields.io/badge/Minecraft-1.21%2B-62B47A?style=for-the-badge" alt="Minecraft 1.21+">
  <img src="https://img.shields.io/badge/Java-21-blue?style=for-the-badge&logo=openjdk&logoColor=white" alt="Java 21">
</p>

## Features

- Main menu with categories, category pages with as many items as you like
- Buy and sell prices per item, either side can be turned off
- Amount picker with -64 / -16 / -1 / +1 / +16 / +64 buttons, a "most I can" button, and a live total
- Shift click to buy a stack or sell everything of that item at once
- `/sell hand [amount]` and `/sell all`
- Optional dynamic prices: buying raises the price, selling lowers it, within limits you set, and prices drift back to base over time
- Item by item pricing for big trades, so nobody can profit from buying and selling straight back
- Renamed, enchanted, damaged, or filled items (like a shulker box with things inside) are never sold by accident
- Trade log in `plugins/RexShop/logs/<date>.log`
- PlaceholderAPI placeholders for current prices and price changes
- Per category and per item permissions
- Folia safe
- Anonymous usage stats through bStats (server owners can turn them off in `plugins/bStats/config.yml`)

## Requirements

- Java 21
- Paper, Purpur, or Folia 1.21+
- Vault and an economy plugin
- PlaceholderAPI, if you want the placeholders

## Install

1. Put the jar in `plugins/`
2. Restart
3. Edit `plugins/RexShop/config.yml` and `plugins/RexShop/shop.yml`
4. Run `/shop reload`

## Commands

| Command | Permission |
|---|---|
| `/shop` | `rexshop.use` |
| `/shop <category>` | `rexshop.use` |
| `/shop price [item]` | `rexshop.use` |
| `/sell hand [amount]` | `rexshop.sell.hand` |
| `/sell all` | `rexshop.sell.all` |
| `/shop open <player> [category]` | `rexshop.admin` |
| `/shop resetprices [item\|all]` | `rexshop.admin` |
| `/shop reload` | `rexshop.admin` |

Buying in the menu needs `rexshop.buy`, selling in the menu needs `rexshop.sell`.

Aliases: `/rexshop`, `/rshop`, `/rexsell`

## Documentation

The pages in [docs/](docs/index.md) drop into a Starlight site at `src/content/docs/rexshop/`. Paste `docs/sidebar.mjs` into the site sidebar.

## Build

```
mvn clean package
```

## License

Licensed under the [GNU Affero General Public License v3.0](LICENSE).
