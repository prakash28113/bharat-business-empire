Read from live Figma developer handoff 62:2079 on 2026-11-17. File da5BPKFd27WVb8e8tg05Hp. These are approved specifications, not claims of implemented Android behavior.

# 3 · Economy model (all on-screen numbers reconcile to this)

Rates

All rates are per minute (/min). Per hour/day only in analytics.

Income ₹2.08 lakh/min = businesses ₹1.70 lakh/min + rent ₹38,400/min. Payroll ₹10,800/min is already netted inside business income.

Offline earnings at 60% efficiency (80% with managers); example 3 h 12 m → ₹2.4 crore (businesses ₹2.0 crore, rent ₹38 lakh, FD ₹60,000, dividends ₹1.4 lakh).

Balance sheet

Net worth ₹3.82 crore = assets ₹4.22 crore − loans ₹40 lakh.

Businesses ₹1.55 crore (37%) · Properties ₹1.03 crore (24%) · Stocks ₹96.4 lakh (23%) · Cash & deposits ₹67.7 lakh (16%) = wallet ₹48.2 lakh + savings ₹12 lakh + FD ₹7.5 lakh.

Group valuation (48) ₹2.58 crore. Konkan valuation ₹39 lakh. Holdings in whole shares (800 / 1,200 / 1,500 / 4,000).

Formatting

Indian grouping: ₹1,23,456 → show ₹1.23 lakh ≥ 1 lakh, ₹1.23 crore ≥ 1 crore, 2 significant decimals max. Never mix L/lakh in one view (HUD may use “L” when width < 72 dp).

Interest quoted “per term”, never p.a. — it is a game mechanic, not a financial product. All currency is fictional.

# 4 · Taxes & rewarded-ad rules (must-pass acceptance criteria)

Rules

R1 Individual tax payments never require an advertisement.

R2 Pay All requires exactly one successfully completed, optional rewarded video.

R3 Watching the video never waives or reduces tax — the full total is deducted.

R4 If the video is skipped, fails, times out or is unavailable, no payment is made and cash is unchanged.

R5 Balance is checked before any ad is requested; if short, show 80 (no ad).

R6 No countdowns, no escalating penalties: a flat 2% late fee after the due date only.

Sequence (pseudo-code)

onPayAll(): total = Σ bills; if (cash < total) → show(80); return

show(78) → onWatch(): show(78b); ads.load(timeout = 8 s)

  onLoadFail / timeout → show(79) · log AD-204

  onShown → onDismiss(rewardEarned=false) → show(79b)

  onUserEarnedReward → ledger.debit(total, bills) atomically → show(81)

Re-check cash inside the debit transaction; if it changed and is now short → refund nothing (nothing taken) → show(80).

Data & edge cases

Bill: {businessId, amount, periodEnd, dueAt, status: due|paid|late}. History rows also log “Not charged” bulk attempts.

Idempotency key per pay-all attempt so a duplicate reward callback cannot double-debit.

Offline: Pay all disabled (Network banner); individual pay works locally and syncs.

Analytics: ad_requested, ad_failed{code}, ad_closed_early, reward_earned, tax_paid{mode}.

# 7 · Tokens, type, assets, animation

Tokens

Collections: Semantic colour (Dark default, Light) 2:45–2:69 · Spacing 2,4,8,12,16,20,24,32,40 · Radius sm/md/lg/xl/full. Export as Compose ColorScheme + Dimens. Real-money buttons use text/primary fill (cream); game-currency buttons use accent/primary (saffron).

Type

Bricolage Grotesque — display & numbers (tabular). Manrope — UI. Mukta / Noto Sans Devanagari, Telugu, Tamil, Bengali for Indic scripts. All sizes in sp; respect system font scale.

Assets

Icons: 24 dp line icons on page 2 → export as Android Vector Drawables. Illustrations/heroes: SVG → VectorDrawable where simple, else WebP @1x–4x. Abstract India map is a deliberate stylised shape (not a survey-accurate boundary) to avoid border disputes and keep it legible at phone size.

Motion

Screen push 280 ms ease-out (shared-axis X). Sheets 240 ms ease-out up / 200 ms down. Income counter rolls each 250 ms. Price flash 400 ms. Success medal scale 0.8→1 300 ms + light haptic. Reduce motion: crossfade only.
