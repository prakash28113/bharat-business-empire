"""Fictional markets v2: seeded Monte Carlo over many strategies. Prices are a function of an integer step counter (never the device clock).
Crypto: log-return jump process with zero MEDIAN drift over the horizon, extreme crashes, rare major rallies. Reports expected return, volatility, loss probability, exploit check.
Run: cd tools && python3 -m economy_sim.markets2"""
import random, math, zlib, os, csv, json
from statistics import median, mean, pstdev

OUT = os.path.join(os.path.dirname(__file__), "..", "..", "docs", "economy")
ASSETS = {  # name: (class, daily sigma, p_crash, crash log-range, p_rally, rally multipliers, daily log drift)
 "Stock low (1.2%/day)":  ("stock", 0.012, 0, None, 0, None, 0.0003),
 "Stock mid (2.5%/day)":  ("stock", 0.025, 0, None, 0, None, 0.0003),
 "Stock high (5%/day)":   ("stock", 0.050, 0, None, 0, None, 0.0006),
 "Crypto (3.5%/day + jumps)": ("crypto", 0.035, 1 / 150, (0.20, 0.50), 1 / 250, (2.0, 2.5, 3.0, 4.0), None),
}
TAX = {"stock": 1000, "crypto": 2000}   # bp on realised profit, same-class loss carry-forward (candidate)

def calibrate_crypto_drift(spec):
    _, s, pc, cr, pr, rm, _ = spec
    e_crash = pc * (math.log(cr[0]) + math.log(cr[1])) / 2
    e_rally = pr * sum(math.log(x) for x in rm) / len(rm)
    return -(e_crash + e_rally)          # daily constant making E[log return] = 0 -> median-flat

def path(model, name, days, rng):
    cls, sig, pc, cr, pr, rm, drift = ASSETS[name]
    if drift is None: drift = calibrate_crypto_drift(ASSETS[name])
    p = 100.0; out = [p]
    for _ in range(days):
        r = rng.gauss(drift, sig)
        if pc:
            u = rng.random()
            if u < pc: r += math.log(rng.uniform(*cr))
            elif u < pc + pr: r += math.log(rng.choice(rm))
        if model == "MR": r += -0.10 * math.log(p / 100.0)      # mean-reverting family (the current game's behaviour), for comparison
        p = max(0.01, p * math.exp(r)); out.append(p)
    return out

def run_strategy(strat, s, cls, cash0=1_000_000.0):
    cash = cash0; qty = 0.0; basis = 0.0; carry = 0.0; peak = 0.0
    def sell(px):
        nonlocal cash, qty, basis, carry
        if qty <= 0: return
        proceeds = qty * px; gain = proceeds - basis; tax = 0.0
        if gain > 0:
            use = min(carry, gain); carry -= use; tax = (gain - use) * TAX[cls] / 10000
        else: carry += -gain
        cash += proceeds - tax; qty = basis = 0.0
    def buy(px, frac):
        nonlocal cash, qty, basis
        spend = cash * frac
        if spend > 0: qty += spend / px; basis += spend; cash -= spend
    n = len(s)
    for t in range(n - 1):
        px, prev = s[t], (s[t - 1] if t else s[t])
        if strat == "hold":
            if t == 0: buy(px, 1.0)
        elif strat == "dca":                         # 1/26 of cash every 7 days
            if t % 7 == 0 and cash > 1: buy(px, 1 / max(1, (n - 1 - t) // 7))
        elif strat == "dip":                         # buy after a -8% day, sell +6% above basis
            if qty == 0 and px < prev * 0.92: buy(px, 1.0)
            elif qty > 0 and px * qty > basis * 1.06: sell(px)
        elif strat == "momentum":
            if qty == 0 and px > prev * 1.05: buy(px, 1.0)
            elif qty > 0 and px < prev: sell(px)
        elif strat == "stoploss":                    # hold, sell if 20% below peak, re-enter after 10 days
            if qty > 0: peak = max(peak, px)
            if t == 0: buy(px, 1.0); peak = px
            elif qty > 0 and px < 0.8 * peak: sell(px); peak = 0.0; reentry = t + 10
            elif qty == 0 and peak == 0.0 and t >= (t if 'reentry' not in locals() else reentry): buy(px, 1.0); peak = px
        elif strat == "trend":                       # 20-day moving average
            if t >= 20:
                ma = sum(s[t - 20:t]) / 20
                if qty == 0 and px > ma * 1.02: buy(px, 1.0)
                elif qty > 0 and px < ma * 0.98: sell(px)
        elif strat == "yolo_crypto_sized":           # all-in at day 0 then panic-sell at -50%
            if t == 0: buy(px, 1.0)
            elif qty > 0 and px < 0.5 * basis / max(qty, 1e-9) : sell(px)
        elif strat == "foresight24":                 # BOUND for a device-clock attacker who can see 1 day ahead (25% of cash/day)
            if s[t + 1] > px: buy(px, 0.25)
            elif qty > 0: sell(px)
    sell(s[-1])
    return cash / cash0 - 1.0

def simulate(days=180, seeds=400):
    rows = []; vol = []
    for name in ASSETS:
        cls = ASSETS[name][0]
        for model in ("RW", "MR"):
            if model == "MR" and cls == "crypto": pass
            rets = {}
            for strat in ("hold", "dca", "dip", "momentum", "stoploss", "trend", "yolo_crypto_sized", "foresight24"):
                rr = []
                for sd in range(seeds):
                    rng = random.Random(zlib.crc32(name.encode()) * 1009 + sd)
                    s = path(model, name, days, rng)
                    rr.append(run_strategy(strat, s, cls))
                rets[strat] = rr
            # realised daily volatility on one reference set
            lr = []
            for sd in range(50):
                rng = random.Random(777 + sd); s = path(model, name, days, random.Random(zlib.crc32(name.encode()) * 1009 + sd))
                lr += [math.log(s[i + 1] / s[i]) for i in range(len(s) - 1)]
            for strat, rr in rets.items():
                srt = sorted(rr)
                rows.append(dict(asset=name, model=model, strategy=strat, days=days, seeds=seeds, median_pct=round(100 * median(rr), 1), mean_pct=round(100 * mean(rr), 1),
                                 p5_pct=round(100 * srt[int(.05 * seeds)], 1), p95_pct=round(100 * srt[int(.95 * seeds)], 1), loss_prob_pct=round(100 * sum(1 for r in rr if r < 0) / seeds, 1),
                                 daily_vol_pct=round(100 * pstdev(lr), 2),
                                 excess_mean_vs_hold_pct=round(100 * (mean(rr) - mean(rets["hold"])), 1)))
    return rows

if __name__ == "__main__":
    rows = simulate()
    with open(os.path.join(OUT, "markets_v2.csv"), "w", newline="") as f:
        w = csv.DictWriter(f, fieldnames=list(rows[0].keys())); w.writeheader(); w.writerows(rows)
    for r in rows:
        if r["model"] == "RW" or r["strategy"] in ("hold", "dip"): print(r["asset"][:22], r["model"], r["strategy"], r["median_pct"], r["mean_pct"], r["loss_prob_pct"], r["excess_mean_vs_hold_pct"])
