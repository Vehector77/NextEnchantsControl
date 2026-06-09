# NextEnchantsControl

A Paper plugin for **Minecraft 1.21.x** (Java 21) that blocks enchantment
effects from triggering inside regions.

- **Vanilla enchantments** - blocked via direct Bukkit Enchantment API
- **EcoEnchants** - blocked via Bukkit Enchantment registry
- **AdvancedEnchantments** (and other lore-based plugins) - best-effort
  blocking by stripping matching lore lines

## How it works

While a player stands inside a region that has blocked enchantments,
the plugin temporarily **strips** those enchantments from every item in
the player's inventory (the original item is serialised into the item's
PersistentDataContainer). When the player leaves the region (or the
enchantment is removed from the config) the original item is restored
byte-for-byte. This makes the enchant simply *not exist* on the item
while the player is in the region - no effects from any plugin can fire.

## Region sources

- **WorldGuard** - configured per region (use the region ID exactly as
  `/rg info <id>` shows it, lowercase).
- **ProtectionStones** - one global list that applies to ALL PS regions.

All four dependencies (WorldGuard, ProtectionStones, EcoEnchants,
AdvancedEnchantments) are **soft** - missing any one of them will NOT
break the plugin.

## Commands

Main command: `/nextenchants` (aliases: `/nec`, `/nextenchantscontrol`)

| Subcommand                                  | Description                              |
|---------------------------------------------|------------------------------------------|
| `/nextenchants reload`                      | Reload `config.yml`                      |
| `/nextenchants info`                        | Show hooked plugins / status             |
| `/nextenchants list`                        | List blocked enchants per target         |
| `/nextenchants block ps <enchant>`          | Add a globally PS-blocked enchant        |
| `/nextenchants block wg <region> <enchant>` | Block an enchant in a WG region          |
| `/nextenchants unblock ps <enchant>`        | Remove from PS global list               |
| `/nextenchants unblock wg <region> <enchant>` | Remove from a WG region list          |

## Permissions

- `nextenchants.admin` - access to all commands (default: op)
- `nextenchants.bypass` - bypass enchantment blocking (default: false)

## Building

Requires JDK 21 and Maven 3.8+.

```bash
mvn clean package
```

The final plugin JAR will be at:
`target/NextEnchantsControl-1.0.0.jar`

Drop it into your server's `plugins/` folder and restart.
