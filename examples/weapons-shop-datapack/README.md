# Weapons shop example

Enables all 54 TACZ default-pack weapons in the Exchange Terminal Weapons tab.
Requires Collection Cases with weapon shop support and the corresponding TACZ gun pack.
Unavailable guns are omitted from the shop.

## Install

Copy `weapons-shop-datapack.zip` or this folder into your world's `datapacks` folder.
Run `/reload`, then reopen the Exchange Terminal.

If you also use `shop-datapack`, load this pack after it (higher priority) so these
weapon definitions override its disabled templates. They intentionally share the
`shop_example` namespace and weapon entry IDs to avoid duplicate listings.

## Prices

Each weapon starts at 1,024 currency units as an example price.
Edit each file in `data/shop_example/shop_entries/weapons/` to set its individual
`price`. Set `enabled` to `false` to disable a weapon. Reload after editing.
If using the ZIP, extract and edit it, then install the edited folder instead of the ZIP.

Guns are unloaded and include no skins or attachments. This pack adds no Tools or Misc listings.
