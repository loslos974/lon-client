# DonutSMP modules for Lon

Open ClickGUI and choose **Donut**, **Combat** or **Misc**. Click an action to run it, or right-click its tile to adjust the available options. You can assign keys to frequently used actions. Everything in this set starts off or unbound.

## Set up selling

1. In **Misc → Sale Lock**, hold an item and choose **Lock Held Type** to protect every stack of its type in Lon's new sale actions. This does not block manual transfers or commands.
2. In **Donut → Sell Basket**, click the exact storage stacks you want. Green stacks are selected. **Save Types** replaces the list for future Auto Sell batches and reminders without selling anything. **Sell** submits just the selected stacks for this sale.
3. Right-click **Auto Sell** to set the threshold, full stacks to keep per type, delay and batch limit. By default it keeps one full stack per type, waits for nine more eligible full stacks and submits up to ten batches at least 45 seconds apart.
4. Open **Auto Sell**, review the list and press **Start Auto Sell**. Toggle it off to stop. Start it again after disconnecting, changing worlds or editing the saved item types or locks.

Sell Hand is the only automatic chest transfer that can select a hotbar stack. Stack transfers skip equipment, named items, containers, enchanted items and other modified stacks. **AH Sell** can list an unlocked held item, including equipment. Check the exact stack and total before pressing **List on AH**.

The chest macros use the visible `/sell` menu. Closing it may finalize the sale. An unknown title, unexpected items, a changed source stack or a timeout stops the transfer. If a chest stays open, check its contents before closing. The ledger distinguishes requests from recognized English sale messages. Server menus, messages and commands can change.

## Donut · 10

**01 · Sell Menu**<br>
Opens the server sell chest for manual use.

**02 · Sell Hand**<br>
Reviews the single plain stack you have selected.

**03 · Sell Match**<br>
Finds matching storage stacks and leaves your configured reserve.

**04 · Farm Sell**<br>
Selects crops, mob drops, common mining blocks or all three for review.

**05 · Sell Basket**<br>
Lets you choose individual stacks for one sale or save their types for later.

**06 · Auto Sell**<br>
Submits limited batches of saved full stacks while stationary and outside recent fights.

**07 · AH Sell**<br>
Previews a held listing by unit or total. The input accepts 2500, 2.5k, 1m and 1b.

**08 · Order Search**<br>
Searches orders for the held item or opens the order menu with an empty hand.

**09 · Worth Check**<br>
Requests the held item's worth or browses values with an empty hand.

**10 · Sell History**<br>
Requests the server's sell history.

## Combat · 15

The hotbar controls change the visible selection and leave it there. No hidden selection changes or automatic switch-backs are used.

**01 · Quick Gap**<br>
Selects and eats one regular or enchanted golden apple from the hotbar, according to your setting.

**02 · Quick Web**<br>
Selects a cobweb and attempts one placement if you are still aiming at the same block face.

**03 · Pearl Refill**<br>
Opens your inventory and quick-moves a stack of pearls from storage when the hotbar has space.

**04 · Quick XP**<br>
Selects an experience bottle and throws one in the direction you are facing.

**05 · Offhand Kit**<br>
Equips a stored totem or shield through the visible inventory. Alternate mode cycles between the two.

**06 · Weapon Cycle**<br>
Selects the next sword, axe or mace in hotbar order.

**07 · Quick Crossbow**<br>
Selects a loaded hotbar crossbow and fires it once.

**08 · Fight Timer**<br>
Reports the start and end of a local countdown based on observed player hits.

**09 · Fight Recap**<br>
Prints your latest fight duration, hits dealt and taken, opponent and totem uses in local chat.

**10 · Pop Counter**<br>
Shows a count when an observed player uses a totem.

**11 · Pearl Ready**<br>
Alerts you when the client's pearl cooldown ends.

**12 · Buff Warnings**<br>
Warns when Strength, Speed or Fire Resistance is about to expire.

**13 · Bow Ready**<br>
Alerts you once each time you reach a full draw.

**14 · Target Check**<br>
Prints visible player health, absorption, armor, distance and held items in local chat.

**15 · Kit Check**<br>
Counts armor pieces and supplies for a melee, crystal or mace loadout.

## Misc · 15

**01 · Sale Ledger**<br>
Lists up to 100 recent submissions and recognized server sale messages for the current session.

**02 · Profit Calc**<br>
Compares selling revenue and cost for a chosen quantity before fees. It sends no commands.

**03 · AH Repeat**<br>
Reopens the last requested price for the same stack and quantity. You review each listing.

**04 · Sale Lock**<br>
Adds or removes item types from your saved list of protected items.

**05 · AH Unit Price**<br>
Adds a per-item price to auction tooltips when Lon recognizes the total.

**06 · Market Pins**<br>
Saves item types for quick auction, order and worth searches, even after you put the items away.

**07 · Shulker Report**<br>
Totals item counts from the contents your client can see inside carried shulker boxes.

**08 · Stock Goal**<br>
Tracks the held item type and alerts you once your inventory reaches the target.

**09 · Harvest Meter**<br>
Estimates gains per minute from inventory increases. Toggle it off to see the final count.

**10 · Sell Reminder**<br>
Alerts you when your saved basket reaches a chosen number of full storage stacks. It never sells.

**11 · Balance**<br>
Requests your DonutSMP account balance.

**12 · Quick Buy**<br>
Opens the server shop for manual purchases.

**13 · Home Key**<br>
Opens the homes menu at zero or requests the numbered home you choose.

**14 · Portal Math**<br>
Converts your X and Z between the Nether and Overworld, including negative coordinates.

**15 · Player Stats**<br>
Requests stats for yourself or a player under your crosshair.

## Verification

Run `gradlew.bat --offline verifyDonutTools` with the project's cached dependencies to check price parsing, sell titles, inventory selection, locks, reserves and chest contents. Live server behavior depends on the server's current menus and permissions.

Command references include the community [DonutSMP command guide](https://donutsmpwiki.com/commands) and [selling commands guide](https://donutsmp.wiki/selling-commands).
