"""Phase 1 corrections: nine player archetypes, randomized runs, recovery matrix, anti-default test, property validation, sensitivity.
Run: cd tools && python3 -m economy_sim.scenarios2   (about a few minutes; deterministic)."""
import os, csv, json, random, statistics as st
from dataclasses import replace
from multiprocessing import Pool
from .params import *
from .engine import City, Profile
from . import catalogue

OUT = os.path.join(os.path.dirname(__file__), "..", "..", "docs", "economy")
BANDS = ((60, 90), (90, 120), (120, 150), (150, 180))
P1 = Params()
P0 = rules_r0(P1)
TWO = ((19 * 60, 12), (21 * 60, 13)); THREE = ((8 * 60, 20), (13 * 60, 20), (21 * 60, 20))
ARCH = {
 "casual (1x25 min, missions, ads sometimes)": Profile("casual", missions=True, ads_cash=1, offline_ad=0.5, tax_ad_waiver=False),
 "highly active (3x20 min, all ads)": Profile("active", sessions=THREE, decide_every=2, missions=True, ads_cash=3, offline_ad=1.0, tax_ad_waiver=True, loans=True),
 "inexperienced (random buys, forgets tax 25%)": Profile("inexp", missions=True, random_buy=0.35, skip_tax_prob=0.25, reserve_frac=0.0, human_like=True),
 "financially conservative (2x reserve, no loans)": Profile("cons", reserve_frac=2.0, decide_every=10, missions=True),
 "aggressive investor (loans, property, low reserve)": Profile("aggr", sessions=TWO, loans=True, property=True, reserve_frac=0.2, missions=True),
 "never watches ads (1x25 min)": Profile("noads"),
 "frequent ad user (1x25 min, all ads)": Profile("ads", missions=True, ads_cash=3, offline_ad=1.0, tax_ad_waiver=True),
 "poor decisions (60% random buys, forgets tax 40%, loans)": Profile("poor", random_buy=0.6, skip_tax_prob=0.4, reserve_frac=0.0, loans=True, missions=True),
 "returning player (away 90 days from day 25)": Profile("ret", missions=True, absent_from_day=25, absent_days=90),
}
def csvw(name, rows):
    with open(os.path.join(OUT, name), "w", newline="") as f:
        w = csv.DictWriter(f, fieldnames=list(rows[0].keys())); w.writeheader(); w.writerows(rows)

def conserved(c, start):
    L = c.L
    exp = start + L["income"] + L["mission"] + L["ad"] + L["iap"] + L["relief"] + L["loan_in"] + L["rent"] - L["prop_tax"] - L["spent"] - L["tax_paid"] - L["penalty_paid"] - L["loan_out"] - c.lux_spent
    return exp == c.cash

def one(args):
    p, city, prof, seed = args
    c = City(p, city, prof, seed)
    sc = round_half_up(p.start_cash_rs * (p.city_cost_factor ** city)) * PAISE
    c.run()
    assert conserved(c, sc), "ledger conservation failed"
    return dict(done=c.done_day, susp=c.n_susp, tax=c.L["tax_paid"], inc=c.L["income"], rent=c.L["rent"], pen=c.L["penalty_paid"], nw=c.net_worth(), arr=sum(c.arr))

def q(xs, f):
    xs = sorted(xs); return xs[min(len(xs) - 1, int(f * len(xs)))]

def archetypes(pool, seeds_r1=16, seeds_r0=4):
    rows = []
    for rules, p, ns in (("R1", P1, seeds_r1), ("R0", P0, seeds_r0)):
        jobs = [(p, c, prof, s) for c in range(4) for prof in ARCH.values() for s in range(1, ns + 1)]
        res = pool.map(one, jobs); i = 0
        for c in range(4):
            for name, prof in ARCH.items():
                rs = res[i:i + ns]; i += ns
                done = [r["done"] for r in rs if r["done"]]
                lo, hi = BANDS[c]
                rows.append(dict(rules=rules, city=CITY_NAMES[c], archetype=name, seeds=ns, finished=f"{len(done)}/{ns}",
                    median_day=int(st.median(done)) if done else None, p10_day=q(done, .1) if done else None, p90_day=q(done, .9) if done else None,
                    target_band=f"{lo}-{hi}", median_in_or_below_band=(int(st.median(done)) <= hi) if done else False,
                    median_within_band=(lo <= int(st.median(done)) <= hi) if done else False,
                    tax_pct_of_income=round(100 * st.mean(r["tax"] / max(1, r["inc"]) for r in rs), 2),
                    suspensions_per_run=round(st.mean(r["susp"] for r in rs), 2), penalties_rs=int(st.mean(r["pen"] for r in rs) // PAISE),
                    rent_rs=int(st.mean(r["rent"] for r in rs) // PAISE)))
    return rows

def recovery(pool):
    slow = Profile("slow")
    rows = []
    jobs = []
    for state in ("paid up before leaving", "ignored tax for 10 days, then left", "trapped (all suspended, cash 0) then left"):
        for N in (30, 60, 90, 180):
            for mode in ("none", "grant-all", "grant-cheapest", "restructure"):
                jobs.append((state, N, mode))
    return pool.map(_rec, jobs)

def _rec(a):
    state, N, mode = a
    p = replace(P1, recovery_mode=("grant" if mode.startswith("grant") else mode), relief_scope=("cheapest" if mode == "grant-cheapest" else "all"))
    base = City(P1, 0, Profile("slow"), 1).run().done_day
    away = 25
    if state.startswith("paid"): prof = replace(Profile("slow"), absent_from_day=away, absent_days=N, max_days=away + N + 260)
    elif state.startswith("ignored"): prof = replace(Profile("slow"), ignore_tax_from=15, ignore_tax_days=10 + N, absent_from_day=away, absent_days=N, max_days=away + N + 260)
    else: prof = Profile("slow", max_days=away + N + 260)
    c = City(p, 0, prof, 1)
    if state.startswith("trapped"):
        c.run(until_day=away - 1)
        for b in range(c.n):
            if c.lvl[b]:
                pr = max(1, c.rate(b) * 174 * 7 * p.tax_bp // 10000)
                c.bills.append(dict(b=b, issued=c.t - 8 * DAY, principal=pr, paid=False, waived=False)); c.susp[b] = True
        c.cash = 0
        c.prof = replace(prof, absent_from_day=away - 1, absent_days=N + 1)
    start_cash = None
    c.run()
    before = c.log[away - 2][2] if len(c.log) > away else 1
    ret = away + N
    rec = next((i + 1 - ret + 1 for i, l in enumerate(c.log) if i + 1 >= ret and l[5] == 0 and l[2] >= 0.95 * before), None)
    delay = (c.done_day - base - N) if c.done_day else None
    return dict(state=state, absent_days=N, recovery_mode=mode, active_days_to_regain_income=rec, finished=c.done_day is not None,
                completion_day=c.done_day, delay_vs_pure_absence_days=delay, free_cash_granted_rs=c.L["relief"] // PAISE,
                penalties_forgiven_rs=c.L["waived"] // PAISE, penalties_paid_rs=c.L["penalty_paid"] // PAISE, suspended_at_end=sum(c.susp))

def defaulting(pool):
    rows = []
    for name, prof, p in (("pays every bill", Profile("slow"), P1),
                          ("never pays, restructures when suspended", Profile("d", deliberate_default=True), P1),
                          ("never pays, no recovery available", Profile("d", deliberate_default=True), replace(P1, recovery_mode="none")),
                          ("never pays, legacy grant-all relief", Profile("d", deliberate_default=True), replace(P1, recovery_mode="grant", relief_scope="all"))):
        c = City(p, 0, prof, 1); c.run(until_day=60)
        c2 = City(p, 0, prof, 1); c2.run()
        rows.append(dict(player=name, net_worth_day60_rs=c.net_worth() // PAISE, completion_day=c2.done_day, suspensions=c2.n_susp, tax_avoided_note="penalties forgiven rs=%d, free grants rs=%d" % (c2.L["waived"] // PAISE, c2.L["relief"] // PAISE)))
    base = rows[0]["net_worth_day60_rs"]
    for r in rows: r["net_worth_vs_payer_pct"] = round(100 * (r["net_worth_day60_rs"] / base - 1), 1)
    return rows

def property_tables():
    rows = []
    for city in range(4):
        c = City(P1, city, Profile("x"), 1)
        end_daily = sum(c.cat[b]["inc"][9] for b in range(c.n)) * 174 // PAISE
        for t in range(P1.prop_tiers):
            price = c.prop_price(t); pr0 = dict(tier=t, level=0); pr3 = dict(tier=t, level=P1.prop_improve_levels)
            net0 = c.prop_rent_day(pr0) * (10000 - P1.prop_tax_bp_of_rent) // 10000; net3 = c.prop_rent_day(pr3) * (10000 - P1.prop_tax_bp_of_rent) // 10000
            invest3 = price + P1.prop_improve_levels * price * P1.prop_improve_cost_bp // 10000
            rows.append(dict(city=CITY_NAMES[city], tier=t, price_rs=price // PAISE, rent_day_net_rs=net0 // PAISE, payback_days_base=round(price / max(1, net0), 1),
                             payback_days_fully_improved=round(invest3 / max(1, net3), 1), net_yield_pct_per_day_base=round(100 * net0 / price, 2),
                             two_slots_fully_improved_rent_pct_of_city_end_daily_income=round(100 * 2 * net3 / PAISE / max(1, end_daily), 2)))
    return rows

def property_effect(pool):
    rows = []
    base = Profile("b", missions=True)
    for city in range(4):
        a = City(P1, city, base, 1); a.run(until_day=60); a2 = City(P1, city, base, 1).run()
        b = City(P1, city, replace(base, property=True), 1); b.run(until_day=60); b2 = City(P1, city, replace(base, property=True), 1).run()
        rows.append(dict(city=CITY_NAMES[city], completion_without_property=a2.done_day, completion_with_property=b2.done_day,
                         rent_share_of_gross_income_pct=round(100 * b2.L["rent"] / (b2.L["income"] + b2.L["rent"]), 1),
                         property_spend_pct_of_all_spend=round(100 * b2.L["prop_spent"] / max(1, b2.L["spent"]), 1),
                         net_worth_day60_without_rs=a.net_worth() // PAISE, net_worth_day60_with_rs=b.net_worth() // PAISE,
                         rent_tax_withheld_rs=b2.L["prop_tax"] // PAISE))
    return rows

def sensitivity(pool, n=60, seed=7):
    rng = random.Random(seed); rows = []
    jobs = []
    for i in range(n):
        d = {k: rng.uniform(0.85, 1.15) for k in ("p0", "q", "g", "h", "tax_bp", "offline_bp")}
        p = replace(P1, p0=P1.p0 * d["p0"], q=P1.q * d["q"], g=P1.g * d["g"], h=P1.h * d["h"], tax_bp=int(P1.tax_bp * d["tax_bp"]), offline_bp=int(P1.offline_bp * d["offline_bp"]))
        jobs.append((p, 0, Profile("slow"), 1))
    res = pool.map(one, jobs)
    done = [r["done"] for r in res if r["done"]]
    rows.append(dict(test="random +-15% on p0,q,g,h,tax,offline jointly (60 draws), slow Hyderabad", finished=f"{len(done)}/{n}", p10=q(done, .1), median=int(st.median(done)), p90=q(done, .9), min=min(done), max=max(done)))
    # one-at-a-time elasticity
    base = City(P1, 0, Profile("slow"), 1).run().done_day
    for k, lo_hi in (("p0", (0.9, 1.1)), ("q", (0.97, 1.03)), ("g", (0.97, 1.03)), ("h", (0.97, 1.03)), ("tax_bp", (0.75, 1.25)), ("offline_bp", (0.8, 1.2)), ("start_cash_rs", (0.5, 1.5))):
        out = {}
        for tag, m in zip(("lo", "hi"), lo_hi):
            v = getattr(P1, k) * m; v = int(v) if isinstance(getattr(P1, k), int) else v
            out[tag] = City(replace(P1, **{k: v}), 0, Profile("slow"), 1).run().done_day
        rows.append(dict(test=f"one-at-a-time {k} x{lo_hi[0]} / x{lo_hi[1]}", finished="", p10=out["lo"], median=base, p90=out["hi"], min=min(out.values()), max=max(out.values())))
    return rows

if __name__ == "__main__":
    with Pool(2) as pool:
        a = archetypes(pool); csvw("archetypes.csv", a)
        r = recovery(pool); csvw("recovery_matrix.csv", r)
        d = defaulting(pool); csvw("default_exploit_test.csv", d)
        pt = property_tables(); csvw("property_tiers.csv", pt)
        s = sensitivity(pool); csvw("sensitivity_v2.csv", s)
        pe = property_effect(pool); csvw("property_effect.csv", pe)
    json.dump(dict(archetypes=a, recovery=r, default=d, property=pt, property_effect=pe, sensitivity=s), open(os.path.join(OUT, "summary_v2.json"), "w"), indent=1)
    print("done")
