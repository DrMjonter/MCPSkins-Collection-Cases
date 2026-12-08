# Shop datapacks

Add item listings with JSON files, alongside your existing `collection_cases` definitions.
Existing case definitions do not need changes. Prices use the configured shop currencies.

## Install the example

Copy `examples/shop-datapack` into your world's `datapacks` folder, run `/reload`, and reopen
the shop. It adds a torch bundle to Misc and an Equipment tab with Create's Extendo Grip.
The grip listing is skipped if Create is not installed. Examples are not bundled into the mod jar.

Both the Exchange Terminal and `/collectioncases shop` request the server's catalog.
Players do not need to install the datapack locally. Both sides need this version of the addon.

## Add an item to Misc

Create `data/my_pack/shop_entries/torches.json`:

```json
{
  "item": "minecraft:torch",
  "count": 16,
  "tab": "misc",
  "price": 8,
  "case_color": "#FFD86B",
  "title": "Torch Bundle",
  "description": "Sixteen torches for your next trip underground."
}
```

The file path gives the listing its ID (`my_pack:torches`). Different listing files can sell
the same item with different prices or quantities.

| Field | Default | Meaning |
| --- | --- | --- |
| `item` | Required | Registered item ID, such as `create:extendo_grip`. |
| `count` | `1` | Quantity per purchase, from 1 to the item's normal maximum stack size. |
| `tab` | `misc` | `tools`, `cases`, `misc`, or a custom tab's full ID. |
| `price` | `100` | Total price for the bundle. `0` displays it as unavailable; maximum 1,000,000. |
| `title` | Item's translated name | Optional listing title, up to 128 characters. |
| `description` | Empty | Up to 1,024 characters; the shop shows at most two lines. |
| `case_color` | `#FFFFFF` | Accent-strip color, using the same field as case definitions. |
| `shop_icon` | Item model | Optional resource texture, e.g. `my_pack:textures/gui/torch.png`. |

Custom icon textures must be available on the client through a resource pack or mod.
Without a custom icon, the shop renders the actual item. A quantity line shows the bundle size.
Item entries have a Buy button; skin previews and collection ownership counts remain specific to cases.
Listings support an optional `components` object using Minecraft 1.21.1 data component JSON.
For example, `"components": {"minecraft:custom_data": {"ConsumableId": "lrtactical:cms"},
"minecraft:max_damage": 5}` preserves a medical item's variant and durability.
Components are limited to 16,384 characters and cannot be combined with `gun_id`.
Invalid component stacks are omitted from the catalog and rejected before payment.

The [Medical datapack](../examples/medical-shop-datapack.zip) adds nine LR Tactical
consumables at 100 currency units each. Put the ZIP in the server world's `datapacks`
folder, run `/reload`, and reopen the terminal. Edit each listing's `price` to adjust it.
LR Tactical and its matching consumable content must be installed. This pack needs the
updated Collection Cases JAR on both server and clients; the component catalog changes
the network protocol. CraftTweaker is not required to use the pack.

## Add a custom tab

Create `data/my_pack/shop_tabs/equipment.json`:

```json
{
  "title": "Equipment",
  "order": 30
}
```

Then use `"tab": "my_pack:equipment"` in an item listing.
`title` defaults to the file path and supports up to 80 characters. `order` defaults to 100
and accepts -10,000 through 10,000. Lower values appear first; equal values sort by tab ID.
Empty tabs are allowed. Header arrows let players reach tabs that do not fit on screen.
Each tab remembers its own list scroll position while the shop screen is open.

Built-in tabs always exist:

| Tab ID | Default title | Order |
| --- | --- | --- |
| `collectioncases:tools` | Tools | 0 |
| `collectioncases:cases` | Cases | 10 |
| `collectioncases:misc` | Misc | 20 |

Override a built-in tab's title or order with its matching file, for example
`data/collectioncases/shop_tabs/tools.json`. Cases still open by default, and the built-in
key stays in Tools. Its price remains `shop.case_key_price` in the server config;
`collectioncases:case_key` is reserved and cannot be replaced by an item listing.

## Reloading and validation

Run `/reload` and reopen the shop after edits. Removed definitions disappear from the next
catalog. The server checks the current entry, item, count, tab and price on every purchase,
so an already-open screen cannot buy a removed listing. If you change a price while a shop
is open, that screen shows the previous price until reopened, but purchases use the current price.

Unknown items are skipped with a log message. Invalid JSON fields are logged and skipped.
Entries pointing at an undefined tab are unavailable until that tab exists.
Standard datapack priority applies when multiple packs define the same file ID.
There are limits of 2,048 item definitions and 125 custom tab definitions per reload.

## Currency conversion and Numismatics

In `collectioncases-server.toml`, `shop.allowConversion` defaults to `true`.
The shop prefers exact payment. If that is not possible, it can accept larger currency
items and return exact change using any configured denomination. `false` requires an exact
payment from the items already in the player's inventory. If the available denominations
cannot make the change, the purchase fails without consuming currency.

Change is returned to the inventory in normal-sized stacks; overflow is dropped at the player.
This applies to case, key, and datapack item purchases. Currency item IDs should appear once;
if duplicated, the first configured value is used.

For Create Numismatics 1.0.20, replace the currency list under `[shop]` with:

```toml
allowConversion = true
currency_items = [
  "numismatics:spur=1",
  "numismatics:bevel=8",
  "numismatics:sprocket=16",
  "numismatics:cog=64",
  "numismatics:crown=512",
  "numismatics:sun=4096"
]
```

For example, a 128-unit key can be purchased with one Crown (512); six Cogs (384)
are returned as change. Installing Numismatics does not automatically replace the existing
currency configuration.

When Create Numismatics is installed and the player carries no configured currency items,
the shop automatically charges their personal bank account. Each shop price unit is one
Spur, so a 128-unit key deducts 128 Spurs. Use the values above to keep inventory and bank
prices consistent. Bank payments work for cases, keys, and datapack items and deduct the
exact price regardless of `allowConversion`.

If the player carries any configured currency, only inventory payment is attempted, even
if it is insufficient or cannot make exact change. Inventory and bank funds are never
combined. Missing accounts or insufficient bank balances leave the balance unchanged and
fail the purchase. Wallets and coin containers are not inspected; cards are not required.
Without Numismatics installed, the shop continues using inventory currency only.

Divisible coin denominations use direct conversion. Nonstandard denominations use a
bounded search of up to 2,000,000 values after dividing by their common factor. A purchase
that cannot be resolved within that limit fails without payment. Conversions producing more
than 4,096 stacks of change are also rejected before any currency is removed.

## Weapons

The example pack includes a Weapons tab and 54 individual listings for the installed TACZ
default gun pack. Copies are also installed in the IceWorld development save's shop datapack.
Every weapon template starts with `enabled: false` and `price: 0`. Weapons are disabled
when `enabled` is omitted. To sell a weapon, set `enabled: true` and provide an explicit
`price` from 1 to 1,000,000 in its datapack listing. There is no default weapon price.

```json
{
  "item": "tacz:modern_kinetic_gun",
  "gun_id": "tacz:ak47",
  "enabled": true,
  "count": 1,
  "price": 1024,
  "tab": "shop_example:weapons",
  "title": "AK-47"
}
```

`gun_id` identifies the actual TACZ weapon, including weapons from other installed gun packs.
It requires `item: "tacz:modern_kinetic_gun"` and `count: 1`. Guns are created through TACZ's
builder with their supported firing mode, no ammunition, and no skin or attachments.
The shop icon uses the same configured gun stack as the purchase reward.
Unavailable guns are omitted when opening the shop and rejected before payment if removed
while the screen is open. Listings are explicit: add another JSON file to sell a new gun.
Existing item listings without `gun_id` keep their previous behavior.

After installing the updated mod, use `/reload` and reopen the shop to refresh the datapack.
Both client and server need the updated mod because the catalog now includes gun IDs.

Disabled weapons are hidden and cannot be purchased, including from an already-open shop
after `/reload`. The Weapons tab itself exists only when supplied by a datapack.

Bank payments require at least one configured Numismatics coin currency. All configured
Numismatics coins must use their native Spur values (1, 8, 16, 64, 512, 4096).
The default emerald/diamond currency configuration does not enable bank payments.
