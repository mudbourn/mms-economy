# mms-economy

A standalone Fabric mod for Minecraft 26.3 (Java 25) that adds a two-tier gem
currency to MMSLive01: a virtual per-player wallet, physical Pice and Colt gems,
a bank, transaction taxes into a server treasury, player-to-player payments and
wholesale deals, a depot-backed marketplace, and a transaction-history ledger.

## Currency

- Wallet: one `long` per player counted in Pice, the minor unit and currency of
  record. Displays as `Colt.Pice`, for example `12.34 Colt`.
- Denomination: 100 Pice make 1 Colt (configurable). Colt is the headline unit.
- Physical gems: `pice` (worth 1) and `colt` (worth 100), plus their storage
  blocks, are deposit and withdraw tokens, not the currency itself.

## Shops

- Depot: a 2x2 wall of four barrels placed as one block. Placing a new depot
  costs 15 Colt (`shopSetupFeePice`) into the Treasury. Each of the four
  barrels opens its own 27-slot chest, and only the owner can open or break it.
  Listings need one of your own depots.
- Guild depot: a depot owned by a guild from mms-dungeons. Members can put items
  in, officers can take items out and manage the shop, and sales pay the guild's
  treasury. Guild shops do not take wholesale requests.
- Breaking a depot hides its shop. The dropped depot item carries the shop's
  id, and placing it again restores the listings, shop name and stock at the
  new spot. A depot item that is destroyed passes its shop to your next new
  depot.
- Shop frame and shop mannequin: decorations placed for free within 35 blocks
  of your depot. Craft a frame from a glow item frame ringed with 8 redstone,
  and a mannequin from an armor stand ringed with 8 redstone. Near a depot, the
  Display items list in the Shops tab also sells them for 50 Pice and 3 Colt,
  paid to the Treasury. Frames show an item. Mannequins take armor,
  a weapon in the left hand and any item in the right hand, by the body part you
  click. Only the owner can use or break them. When the depot is broken or out
  of range they return to you with their items.
- Shop shelf and shop showcase, with Furnish installed: use one on a Furnish
  shelf or showcase within 35 blocks of your depot to lock it to you. Only you
  can use or break it after that, and hoppers cannot pull from it. Craft them
  from any Furnish shelf or showcase ringed with 8 redstone, or buy them from
  the Display items list for 1 Colt and 1.5 Colt. Breaking the block returns
  the shop shelf or showcase to you, and the lock stays when the depot moves.

## Server shop

The Shops tab has an admin-priced server shop. Players sell to it at the listed
price and buy at 1.5x from its stock or 3x minted to order, standing at their
own depot. Each further unit in stock lowers what the server pays
(`serverSellHalfStock`).

Prices live in `config/mms_economy_buylist.json`, item id to `sell` (in Pice),
`category` (`unobtainable`, `treasure` or `valuable`) and an optional `limit`
above 0 for other mods to read. `/eco buylist reload` reads it again.

Other mods can add entries to the list. What each one has offered is recorded in
`config/mms_economy_buylist_seeded.json`, so existing prices are kept and a
removed entry stays removed. An empty list ignores that record and is filled
again at the next start. They can also close the server shop, which hides its
page and refuses every trade with it. The `/eco library` admin commands keep
working.

## Commands

- `/pay <player> <amount>`: taxed transfer between online players.
- `/deal offers`, `/deal list`, `/deal add <lotSize> <price>` (held item),
  `/deal remove <id>`, `/deal order <offerId> <lots>`, `/deal accept|decline|cancel <id>`:
  wholesale trade between depot owners. The Deals tab of the depot menu does
  the same and also takes requests against regular shop listings. The buyer's
  money is escrowed until the seller accepts, the goods travel until the next
  in-game day, then land in the buyer's depot and the seller is paid.
- `/eco balance [player]`, `/eco deposit|withdraw <amount>` (at a bank),
  `/eco history`, `/eco market [buy <index>]`, `/eco shop list <price>|unlist
  <index>`, `/eco sell <count>` (server-sell at a bank).
- `/bill create <player> <amount> <intervalDays> <lateRatePercent> <label>`:
  ask a player to pay you a recurring bill; they start it with `/bill accept
  <id>`. `/bill pay <player> <amount> <intervalDays> [late <percent>] <label>`
  starts a recurring payment from you (a salary) at once. `/bill list` shows
  bills and debts, `/bill cancel <id>` ends a bill (debt stays owed).
- `/bond market` and `/bond buy <offering>`: invest in a bond from the
  Treasury or a player and receive a bearer bond item. Use a bond at a bank to
  store it in your vault, and `/bond vault` and `/bond withdraw` to list and
  take bonds out. `/bond issue <principal> <ratePercent> <couponDays>
  <termDays> <lateRatePercent> <count>` puts your own bonds on the market
  (couponDays is 7 or 30, rate up to 6.5%), and `/bond cancel <offering>`
  withdraws the unsold ones.
- `/loan request <lender> <principal> <ratePercent> <periodDays>
  <installments> <lateRatePercent>`: ask a player to lend you money
  (periodDays is 7 or 30, rate up to 6.5% per payment); they use `/loan
  accept` and receive a loan deed. `/loan bank <amount> <installments>`
  borrows from the bank while standing at one. `/loan list` shows your loans
  and `/loan repay <id>` pays one off early.
- Admin: `/eco bond issue <principal> <ratePercent> <couponDays> <termDays>
  <count>`, `/eco bond list`, `/eco bond cancel <offering>`.
- Admin: `/eco give|take <player> <amount>`, `/eco treasury balance|pay|take`,
  `/eco config [key [value]]`, `/eco buylist reload`.

## Bills, bonds and loans

Bills and bonds run on the in-game day clock. A charge that cannot be paid
becomes a debt that grows by its late rate each day and is collected from the
payer's wallet once a day and on join. Bills are taxed at `taxBillBps`; only the
interest of a bond redemption is taxed, at `taxBondBps`. Bond terms live on the
server, so copied bond items cannot be redeemed twice.

A bond is an investment: the buyer pays the principal to the issuer (the
Treasury or the player who put the offering on the market), collects coupons,
and gets the principal back at maturity.

A loan is borrowed money: the lender (a player or the bank) hands over the
principal and the borrower repays it in equal installments, each with flat
interest on the original principal. The bank lends Treasury money on the
`bankLoan*` config terms: a player may owe it up to `bankLoanBasicMaxPice`
(C200), or up to `bankLoanMaxPice` (C1000) while their balance is at least
`bankLoanStandingBalancePice` (C500) and their history holds at least
`bankLoanStandingTransactions` (5) transactions of
`bankLoanStandingTransactionPice` (C100) or more, bank loan rows excluded. Loan time passes only while the borrower is online
and active: an installment falls due after `periodDays * 20` minutes of the
borrower's active play (idle for over five minutes does not count), and a
missed payment becomes a debt whose late rate also grows per 20 minutes of
active play. Only the interest paid to a player lender is taxed, at
`taxLoanBps`. `/loan repay` settles a loan for the principal left plus one
period of interest. The lender's loan deed is a record: using it shows what
is still owed.

Bonds pay weekly (7 days) or monthly (30 days), and a coupon pays only while
the bond sits in a bank vault and the vault owner was actively online for the
whole period (`couponDays * 20` minutes; idle for over five minutes does not
count). A period that misses the gate does not charge the issuer: its interest
is carried to the next period that meets it. At maturity the principal is due,
and carried interest is paid only if the final period meets the gate, otherwise
it is forfeited.

## Build

```bash
./gradlew build
```

`./gradlew build` is the correctness gate; `runClient` and `runServer` launch a
dev instance under `run/`. Versions are pinned in `gradle.properties`.

## Attribution

Gem textures (Pice from carnelian, Colt from citrine, and the block variants) are
from Silent's Gems by SilentChaos512, MIT licensed
(https://github.com/SilentChaos512/SilentGems), reused under their own ids. The
bank block textures and the bank sound cues are original work by the mod author.
Wallet and history storage use Cardinal Components
(https://github.com/Ladysnake/Cardinal-Components-API).
