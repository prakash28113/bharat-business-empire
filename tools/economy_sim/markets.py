"""Fictional 24/7 markets: Monte Carlo of price models and player strategies (200 seeds). Realized-profit tax with same-class loss carry-forward."""
import random, math, zlib
from statistics import median, mean

STOCK = {"S1 low (2%/day) [blueprint]": 0.02, "S2 mid (5%/day) [blueprint]": 0.05, "S3 high (10%/day) [blueprint]": 0.10,
         "S1 low (1.2%/day) [proposed]": 0.012, "S2 mid (2.5%/day) [proposed]": 0.025, "S3 high (5%/day) [proposed]": 0.05}
P_CRASH, P_RALLY = 0.004, 0.002           # ~1 crash per 250 days, ~1 rally per 500 days
JUMP_EV = P_CRASH * (0.065 - 1) + P_RALLY * (6.0 - 1)
TAX = {"stock": 1000, "crypto": 2000}     # basis points on realized profit (candidate)

def path(model, kind, sigma, days, rng):
    """Daily closes. 'RW' = martingale-ish random walk (recommended); 'MR' = mean-reverting (current game's model family)."""
    p = 100.0; out = [p]
    for _ in range(days):
        if kind == "crypto":
            r = rng.gauss(0, sigma)
            u = rng.random()
            if u < P_CRASH: r = math.log(rng.uniform(0.03, 0.10))        # crash: -90% .. -97%
            elif u < P_CRASH + P_RALLY: r = math.log(5 if rng.random() < .8 else 10)   # rare 5x / 10x rally
            r -= math.log(1 + JUMP_EV)                                    # jumps carry no free expected drift; median path stays ~flat (risk, not edge)
        else:
            r = rng.gauss(0.0004, sigma) - 0.5 * sigma * sigma
        if model == "MR":
            r += -0.12 * math.log(p / 100.0)                              # strong pull to a fixed base: predictable
        p = max(0.01, p * math.exp(r)); out.append(p)
    return out

def run_strategy(strat, series, cls, cash0=1_000_000.0):
    cash = cash0; qty = 0.0; basis = 0.0; carry = 0.0; taxpaid = 0.0
    def sell(price):
        nonlocal cash, qty, basis, carry, taxpaid
        if qty <= 0: return
        proceeds = qty * price; gain = proceeds - basis
        tax = 0.0
        if gain > 0:
            use = min(carry, gain); carry -= use; taxable = gain - use; tax = taxable * TAX[cls] / 10000
        else: carry += -gain
        cash += proceeds - tax; taxpaid += tax; qty = 0.0; basis = 0.0
    def buy(price, frac):
        nonlocal cash, qty, basis
        spend = cash * frac
        if spend <= 0: return
        qty += spend / price; basis += spend; cash -= spend
    for t in range(len(series) - 1):
        px = series[t]
        prev = series[t - 1] if t else px
        if strat == "hold":
            if t == 0: buy(px, 1.0)
        elif strat == "dip":                       # buy after a -8% day, sell after +6% above basis
            if qty == 0 and px < prev * 0.92: buy(px, 1.0)
            elif qty > 0 and px * qty > basis * 1.06: sell(px)
        elif strat == "momentum":
            if qty == 0 and px > prev * 1.05: buy(px, 1.0)
            elif qty > 0 and px < prev: sell(px)
        elif strat == "foresight24":               # BOUND for a clock-peeking attacker who sees one day ahead, 25% of cash per day
            nxt = series[t + 1]
            if nxt > px * 1.0: buy(px, 0.25)
            elif qty > 0: sell(px)
    sell(series[-1])
    return cash / cash0 - 1.0, taxpaid / cash0

def simulate(days=180, seeds=200):
    rows = []
    cases = [("stock", m, n, s) for m in ("RW", "MR") for n, s in STOCK.items()] + [("crypto", m, "crypto (7%/day + jumps)", 0.07) for m in ("RW", "MR")]
    for cls, model, name, sigma in cases:
        for strat in ("hold", "dip", "momentum", "foresight24"):
            rets, crashes, big = [], 0, 0
            for sd in range(seeds):
                rng = random.Random(sd * 7919 + zlib.crc32(name.encode()) % 1000)
                s = path(model, cls, sigma, days, rng)
                r, _ = run_strategy(strat, s, cls)
                rets.append(r)
                if min(s) < 10.0: crashes += 1
            rets.sort()
            rows.append(dict(asset_class=cls, model=model, asset=name, strategy=strat, days=days, seeds=seeds,
                             median_pct=round(100 * median(rets), 2), mean_pct=round(100 * mean(rets), 2),
                             p5_pct=round(100 * rets[int(.05 * seeds)], 1), p95_pct=round(100 * rets[int(.95 * seeds)], 1),
                             loss_prob_pct=round(100 * sum(1 for r in rets if r < 0) / seeds, 1),
                             paths_with_90pct_drawdown_pct=round(100 * crashes / seeds, 1)))
    return rows
