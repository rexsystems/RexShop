---
title: Dynamic prices
description: How prices move with trading.
---

With dynamic prices on, every item bought pushes its price up a little and every item sold pushes it down. When nobody trades, the price drifts back to the base price from `shop.yml`.

```yaml
dynamic-pricing:
  enabled: true
  percent-per-item: 0.05
  min-multiplier: 0.5
  max-multiplier: 2.0
  recovery-half-life-minutes: 60
  save-interval-minutes: 5
```

## How it works

- `percent-per-item: 0.05` means 64 diamonds bought raise the diamond price by 3.2%, and 64 sold lower it by 3.2%
- The price stays between base × `min-multiplier` and base × `max-multiplier`
- After `recovery-half-life-minutes`, half of the change is gone. After twice that, three quarters, and so on. `0` means prices only move when players trade
- Buy and sell prices move together, so the gap between them stays the same in percent

Big trades are priced one item at a time, so buying 500 costs more than 500 × the current price. Buying a batch and selling it straight back walks over the same prices, so it can never make money.

## Per item

```yaml
diamond:
  buy: 500
  sell: 100
  dynamic: {percent-per-item: 0.2, min-multiplier: 0.4, recovery-half-life-minutes: 30}
cobblestone:
  buy: 1
  sell: 0.1
  dynamic: false
```

## Where it is saved

Current changes are kept in `prices.yml`, written every `save-interval-minutes` and when the server stops. `/shop resetprices [item|all]` puts prices back to base.

## Showing the trend

`{trend}` in lore and messages shows `trend-up`, `trend-down`, or `trend-stable` from the config, with `{percent}` filled in.
