# Managed supplies integration (draft; no Play change)

Inspected draft #27 at 42c2df4f4c95e3e87531949d2579929ccf52a2b8.
SupplyManager only calculates a proposal. It starts from available cash, uses
the existing refill price, and never modifies BusinessSupplies or authorizes a
purchase. It accepts the existing standard/Seth Pass offline limits. Its
business-specific SKUs are placeholders until approved/configured in Play.

## Gameplay/time transaction

1. Introduce a separate opt-in salaried-manager flag for each business; do not
   silently convert a legacy simulation.managers[j] (already purchased using
   in-game cash) to a new automatic debit. Keep its existing income bonus and
   existing non-supply economy behavior. Quote the new daily salary and stock
   cost before enabling, and allow manager auto-refill to be paused. A purchased
   permanent manager fixes the business and waives daily salary, not supplies.
2. In advance, use the plan only for active supply-mode businesses with the
   new opt-in or valid permanent entitlement. Pass existing stock after initial
   activation, share the same wallet across shops, and use the plan's absolute
   post-interval stock and matched production duration once; do not call consume
   again. Do not bill unbuilt, unowned, or suspended shops. Offline Tax.activeFraction
   gives the time before suspension; derive the interval from exact capped
   start/end. If split around construction, keep each subinterval's end from
   the same captured clock. For online clock changes continue to measure earned
   seconds monotonically; an unusable wall clock must not authorize salary. Do
   not let an unconfirmed offline bonus pay for automatic refill.
3. Collect salary, stock and ledger deltas in memory. Do not perform refill saves
   between wallet/stock mutation and advancing the earnings watermark. Critical:
   advance → accrueTaxes → autoPayTaxes can call save while lastSaved still
   identifies the old interval. advanceAway may invoke this several times
   around construction. Add an outermost settlement guard; nested save/cloud
   requests defer. After all subintervals, persist a single snapshot with the
   new saved checkpoint, cash, stock, paidUntil, income/taxes and construction
   state. Use the already captured end time rather than reading time again
   inside advanceAway. No interval can be durably credited with an old checkpoint.
   Do not mark it saved or permit cloud upload/interactive purchases based on
   uncommitted manager funds.
4. The bank ledger/tax log write separate SharedPreferences. Buffer rows during
   settlement; publish only after commit. If exact crash-consistency of rows is
   required, store event IDs with the transaction and replay idempotently.
   Toasts/cloud upload also wait for successful commit. On failure either restore
   full prior in-memory state including runtime bookkeeping, or keep one pending
   immutable snapshot, block dependent actions, and retry that exact snapshot.
   Never replan against on-screen balances that already include uncommitted
   work. A kill before commit resumes from old consistent state; a kill after
   commit reads the new checkpoint.
5. Treat salary and supplies as separate accounting debits, not part of the
   70% away bonus or a reduction in taxable gross unless explicitly requested.
   Show “salary unpaid” or “not enough cash for supplies” instead of implying
   that a manager replenishes free stock.

## Save and Billing

- SaveCodec normalizes a whitelist: add per-business opt-in and paidUntil;
  existing saves read false and 0. Clear hired agreement on sale of last unit
  and new game; never clear permanent Play rights. Keep identifiers append-only.
  Test migrating, corrupt clocks and stale older clients stripping state. If a
  version boundary is needed, accept old saves and preserve the existing
  unsupported-future-version protection.
- Production Store already supports ONE_TIME, nonconsumable acknowledgment
  and queryPurchasesAsync in addition to consumable packs. For managers, only
  accept the matching purchased single SKU, persist idempotent ownership after
  valid delivery and before acknowledging, then retry failed acknowledgment
  from Play. Clear stale cache only from authoritative success, not an offline
  or failed query. Rights must survive game reset, company listing, reinstall,
  stale restored progress, and never transfer shops. Play should be authoritative
  for permanent rights independent of progress; preserve per-SKU evidence if
  progress caches it. Never conflate a nonconsumable token with pack consumption.
  Show Play's actual formatted live price; ₹199 is the targeted India base price.
  Do not start checkout when Play offers are unavailable.
- Before enabling: license-test purchases of two SKUs, restart/restore,
  callback replay, pending/cancellation/refund, failed save then retry, process
  kill before/after save/ack, rebuild sold business, older cloud state, and no
  cross-business mis-grant.

### Restore ordering

A newer manager restore or a genuine purchase invalidates older queued
manager inventory and receipt callbacks, so a delayed result cannot hide
an entitlement just purchased or regrant one from an outdated snapshot.
The manager still gets saved before an unacknowledged receipt is confirmed.
The production-debug host suite passed 165 tests, including the three
restore-order cases. Real no-charge Play purchase and restore are still
required; no catalog, rollout, or city changes were made.

### Empty-stock salary safeguard

A salaried manager only starts a shift for an empty shop when the in-game
wallet covers both that day's salary and the first normal refill. With too
little cash, the wallet, stock and paid-through date stay untouched. A
stocked shop can still open without buying another refill, and previously
paid shifts and permanent managers do not pay a second salary. Four focused
tests cover short wallets, the exact threshold, stocked and prepaid behavior,
and a shift expiring just as the last supply is used. The production-debug
suite passed all 169 checks. This is an in-game cash change, not a Play
price, receipt, subscription, or catalog change.

### Manager copy in all four game languages

The supply sheet, salaried manager panel and permanent manager Store card
now distinguish in-game salary/refills from the real-money one-time
purchase in English, Telugu, Hindi and Hinglish. The Store CTA shows the
unchanged live price supplied by Play. Recovery and unlock messages keep
the original business mapping, save flow, and price guard. Host tests:
172 production, 169 QA. On-phone text fit and actual Play checkout remain
separate; no storefront change or release was made.
