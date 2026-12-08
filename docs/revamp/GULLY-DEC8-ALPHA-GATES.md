# Gully Tycoon playtest fixes and managers — Closed Alpha
The fix build restores shortcuts after Kirana, prevents Hustles from bouncing home,
honors the displayed refill bundle, shows spendable cash, and spaces Real Estate and
map controls. The regular map and immersive map reserve at least 64 dp at the bottom
for the 48 dp resize control plus its 12 dp margin and a 4 dp gap.

## Managers
- Salaried auto-refill is explicitly opt-in per business. It is not the old income
  bonus. Checkout displays the daily in-game salary; the current test schedule is
  a minimum ₹10 game cash, or 20% of a full refill at the current scale. Supplies
  remain an in-game cost. Pause keeps the prepaid remainder. A salary is paid
  at most once per eligible 24-hour window, never after retroactive daily debt.
- Daily salary and stock expenses are planned from available cash, not forecast
  revenue. The runtime saves those debits together with stock, completed sales
  and the elapsed-time checkpoint. Nested tax autosave waits for the enclosing
  interval. Starting over or merging/selling all units ends the rental contract.
- The permanent manager is an INAPP non-consumable for one named business.
  Purchase UI requires Billing's actual INR 199 price and the `permanent`
  purchase option, never a placeholder. Durable grant precedes acknowledgment,
  purchase never consumes, restore is per-SKU, and an authoritative INAPP
  response can remove refunded rights. Play is authoritative; cached
  entitlements survive a game reset and offline use. No SKU is enabled here.
- QA build uses fake billing by design. Production checkout is off unless
  `-PgullyPermanentManagers=true` is combined with the explicit closed Alpha
  supply build and an independently checked unused code.

## Release requirements
1. Verify the new upload key is active in the real Play Console. Do not upload
   the previously signed build 21: it does not contain these fixes. Do not
   send the private key, its passphrase, or Play credentials.
2. Create/verify the 12 business-specific IDs in `SupplyManager.java` as one-time
   non-consumables, India only at the quoted ₹199, option ID `permanent`, no
   rental/multi-quantity. Confirm actual price, tax treatment, and offer
   eligibility before enabling checkout. No Play product has been created here.
3. On the real package with license testers, test two different managers,
   cancellation/pending, refill/renewal, restore/reinstall, a repeat receipt,
   refund/revocation, and the existing Play purchase/cloud-save gates.
4. Verify Android screen/touch results, highest Play version, active upload
   certificate and signed AAB; use only existing Closed testing → Alpha.
   Keep Production and city scope unchanged. No upload or submission yet.
