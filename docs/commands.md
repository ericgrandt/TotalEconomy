---
layout: default
title: Commands
nav_order: 4
---

# Commands

Parameters in `<angle brackets>` are required and parameters in `[square brackets]` are optional.

| Command                                      | Description                                                                      | Permission             |
|----------------------------------------------|----------------------------------------------------------------------------------|------------------------|
| `/balance [currency]`                        | Show your balance. Uses the default currency unless you name another one.        | `totaleconomy.balance` |
| `/pay <player> <amount> [currency]`          | Pay an online player. Uses the default currency unless you name another one.     | `totaleconomy.pay`     |
| `/teadmin balance <player> [currency]`       | Show a player's balance. Uses the default currency unless you name another one.  | `totaleconomy.admin`   |
| `/teadmin set <player> <amount> [currency]`  | Set a player's balance. Uses the default currency unless you name another one.   | `totaleconomy.admin`   |
| `/teadmin give <player> <amount> [currency]` | Give money to a player. Uses the default currency unless you name another one.   | `totaleconomy.admin`   |
| `/teadmin take <player> <amount> [currency]` | Take money from a player. Uses the default currency unless you name another one. | `totaleconomy.admin`   |

## Notes

- `currency` is the currency's code, such as `USD`. Press Tab to see the available codes.
- The smallest amount you can pay is `0.01`.
- You can't pay yourself, and you can't pay more than your balance.
