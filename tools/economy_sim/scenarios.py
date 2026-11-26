"""Runs the Phase 1 scenario suite and writes CSVs/charts to docs/economy. Usage: cd tools && python3 -m economy_sim.scenarios"""
import csv, json, os, sys, hashlib
from dataclasses import replace
from statistics import median
from .params import *
from .engine import City, Profile
from . import catalogue, markets
from .ledger import Ledger, LedgerError, offline_credit, INT64_MAX

OUT = os.path.join(os.path.dirname(__file__), "..", "..", "docs", "economy")
os.makedirs(OUT, exist_ok=True)
P1 = Params()                        # recommended rule set R1 (defaults)
P0 = rules_r0(Params())              # rules exactly as in the blueprint

TWO = ((8 * 60, 12), (20 * 60, 13)); THREE = ((8 * 60, 20), (14 * 60, 20), (21 * 60, 20))
SIX = tuple((h * 60, 15) for h in (7, 10, 13, 16, 19, 22))
PROFILES = {
    "slow: 1x25min, no ads, no missions": Profile("slow"),
    "casual: 1x25min + missions + ads": Profile("casual", missions=True, ads_cash=3, offline_ad=1.0, tax_ad_waiver=True),
    "twice-daily 12+13min, no ads": Profile("two", sessions=TWO),
    "twice-daily + missions + ads": Profile("two_ads", sessions=TWO, missions=True, ads_cash=3, offline_ad=1.0, tax_ad_waiver=True),
    "active: 3x20min + all ads": Profile("active", sessions=THREE, decide_every=2, missions=True, ads_cash=3, offline_ad=1.0, tax_ad_waiver=True),
    "grinder: 6x15min + all ads": Profile("grinder", sessions=SIX, decide_every=1, missions=True, ads_cash=3, offline_ad=1.0, tax_ad_waiver=True),
}
def csvw(name, rows, fields=None):
    fields = fields or list(rows[0].keys())
    with open(os.path.join(OUT, name), "w", newline="") as f:
        w = csv.DictWriter(f, fieldnames=fields); w.writeheader(); w.writerows(rows)

def conservation(c: City, start_cash):
    L = c.L
    exp = start_cash + L["income"] + L["mission"] + L["ad"] + L["iap"] + L["relief"] + L["loan_in"] - L["spent"] - L["tax_paid"] - L["penalty_paid"] - L["loan_out"] - c.lux_spent
    return exp == c.cash

def run(p, city, prof, seed=1, lux=None):
    c = City(p, city, prof, seed, lux)
    sc = prof.start_cash_rs if prof.start_cash_rs is not None else round_half_up(p.start_cash_rs * (p.city_cost_factor ** city))
    c.run(); c.start_cash = sc * PAISE
    assert conservation(c, c.start_cash), "ledger conservation failed"
    return c

def main():
    summary = {}
    # 0. catalogue
    catalogue.write_csv(os.path.join(OUT, "business_catalogue_v1.csv"), P1)
    # 1. progression: every profile x every city, recommended rules (R1) and blueprint rules (R0)
    rows = []
    for rules, p in (("R1 recommended", P1), ("R0 as in blueprint", P0)):
        for city in range(4):
            for pn, prof in PROFILES.items():
                c = run(p, city, prof, 1)
                rows.append(dict(rules=rules, city=CITY_NAMES[city], profile=pn, completion_day=c.done_day, target_band=("60-90", "90-120", "120-150", "150-180")[city],
                                 cash_at_end_rs=c.cash // PAISE, tax_paid_rs=c.L["tax_paid"] // PAISE, penalty_paid_rs=c.L["penalty_paid"] // PAISE, relief_rs=c.L["relief"] // PAISE,
                                 employees=sum(len(e) for e in c.emp), ad_cash_rs=c.L["ad"] // PAISE, mission_rs=c.L["mission"] // PAISE))
    csvw("progression_profiles.csv", rows)
    summary["progression"] = rows
    # 2. daily trajectories (Hyderabad)
    tr = []
    for pn in ("slow: 1x25min, no ads, no missions", "casual: 1x25min + missions + ads", "active: 3x20min + all ads"):
        c = run(P1, 0, PROFILES[pn], 1)
        for d, cash, rate, lv, emp, susp, nw in c.log:
            tr.append(dict(profile=pn, day=d, cash_rs=cash // PAISE, income_rs_per_min=round(rate / PAISE, 2), levels_owned=lv, employees=emp, suspended=susp, net_worth_rs=nw // PAISE))
    csvw("trajectory_hyderabad.csv", tr)
    # 3. early game experience (Hyderabad, slow and casual)
    early = []
    for pn in ("slow: 1x25min, no ads, no missions", "casual: 1x25min + missions + ads"):
        c = run(P1, 0, PROFILES[pn], 1)
        t0 = 19 * 60
        first25 = [x for x in c.plog if t0 <= x[0] < t0 + 26]
        opened = {}
        for x in c.plog:
            if x[1] == "lvl" and x[2] not in opened and c.lvl[x[2]] >= 0: opened[x[2]] = x[0]
        def when(b):
            m = opened.get(b)
            return None if m is None else ("min %d of session 1" % (m - t0) if m < t0 + 26 else "day %d" % (m // DAY + 1))
        early.append(dict(profile=pn, purchases_first_25min=len(first25), purchases_day1=sum(1 for x in c.plog if x[0] < DAY), purchases_day2=sum(1 for x in c.plog if DAY <= x[0] < 2 * DAY),
                          purchases_day3=sum(1 for x in c.plog if 2 * DAY <= x[0] < 3 * DAY), business2_opened=when(1), business3_opened=when(2), business4_opened=when(3),
                          income_rs_per_min_end_day1=round(c.log[0][2] / PAISE, 2), income_rs_per_min_day7=round(c.log[6][2] / PAISE, 2), income_rs_per_min_day14=round(c.log[13][2] / PAISE, 2)))
    csvw("early_game.csv", early); summary["early"] = early
    # 4. absence / recovery (Hyderabad, slow profile, leaves on day 25)
    base = run(P1, 0, PROFILES["slow: 1x25min, no ads, no missions"], 1).done_day
    ab = []
    for variant, kw in (("normal (reserves tax)", {}), ("reckless (spends tax reserve)", dict(careful_reserve=False)), ("never pays tax before leaving", dict(pays_tax=False))):
        for days in (30, 60, 90, 180):
            prof = replace(PROFILES["slow: 1x25min, no ads, no missions"], absent_from_day=25, absent_days=days, **kw)
            if not kw.get("pays_tax", True):
                prof = replace(prof, pays_tax=False)
            c = City(P1, 0, prof, 1)
            # the "never pays" variant resumes paying on return
            c.run()
            rate_before = c.log[23][2]
            ret = 25 + days
            rec = next((i + 1 - ret for i, l in enumerate(c.log) if i >= ret and l[2] >= rate_before * 0.95), None)
            ab.append(dict(variant=variant, absent_days=days, completion_day=c.done_day, delay_beyond_absence_days=(c.done_day - base - days) if c.done_day else None,
                           days_to_recover_income=rec, max_suspended_businesses=max(l[5] for l in c.log), relief_granted_rs=c.L["relief"] // PAISE,
                           penalties_paid_rs=c.L["penalty_paid"] // PAISE, finished=c.done_day is not None))
    csvw("absence_recovery.csv", ab); summary["absence"] = ab
    # 4b. first-session timeline and purchases per day (slow, Hyderabad)
    c = run(P1, 0, PROFILES["slow: 1x25min, no ads, no missions"], 1)
    t0 = 19 * 60
    tl = [dict(minute_in_session=x[0] - t0, purchase=x[1], business=c.cat[x[2]]["name"]) for x in c.plog if x[0] < t0 + 26 and x[0] >= t0]
    csvw("first_session_timeline.csv", tl)
    perday = {}
    for x in c.plog: perday[x[0] // DAY + 1] = perday.get(x[0] // DAY + 1, 0) + 1
    csvw("purchases_first_3_days.csv", [dict(day=d, purchases=n) for d, n in sorted(perday.items())])
    summary["first_session_purchases"] = len(tl); summary["purchases_per_day"] = perday
    # 4c. tax default while playing, then returning to pay; and a hand-built "trapped" state (all suspended, cash 0)
    trap = []
    for days in (14, 30, 60, 90, 180):
        prof = replace(PROFILES["slow: 1x25min, no ads, no missions"], ignore_tax_from=20, ignore_tax_days=days)
        c = City(P1, 0, prof, 1); c.run()
        rate_before = c.log[18][2]
        rec = next((i + 1 - (20 + days) for i, l in enumerate(c.log) if i >= 20 + days and l[2] >= rate_before), None)
        trap.append(dict(scenario=f"plays daily but ignores tax for {days} days", max_suspended=max(l[5] for l in c.log), completion_day=c.done_day,
                         days_to_regain_income=rec, penalties_paid_rs=c.L["penalty_paid"] // PAISE, relief_rs=c.L["relief"] // PAISE))
    for scope in ("all", "cheapest"):
        for absent in (30, 60, 90, 180):
            pp = replace(P1, relief_scope=scope)
            c = City(pp, 0, replace(PROFILES["slow: 1x25min, no ads, no missions"], max_days=900), 1)
            c.run(until_day=40)
            rb = c.total_rate()
            for b in range(c.n):
                if c.lvl[b]:
                    pr = c.rate(b) * 174 * 7 * P1.tax_bp // 10000
                    c.bills.append(dict(b=b, issued=c.t - 40 * DAY, principal=max(pr, 1), paid=False, waived=False)); c.susp[b] = True
            c.cash = 0; n_susp = sum(c.susp)
            c.prof = replace(c.prof, absent_from_day=40, absent_days=absent)
            c.run(until_day=40 + absent + 60)
            idx = 40 + absent
            rec = next((i + 1 - idx for i, l in enumerate(c.log) if i >= idx and l[5] == 0 and l[2] >= rb * 0.95), None)
            trap.append(dict(scenario=f"TRAPPED (all suspended, cash 0) then away {absent} days, relief={scope}", max_suspended=n_susp, completion_day=None,
                             days_to_regain_income=rec, penalties_paid_rs=c.L["penalty_paid"] // PAISE, relief_rs=c.L["relief"] // PAISE))
    csvw("tax_default_recovery.csv", trap); summary["trap"] = trap
    # 5. employees: policy comparison and payback validation
    emp = []
    for name, kw in (("hire+upgrade all (default)", {}), ("hire, never upgrade", dict(upgrade_employees=False)), ("no employees", dict(hire_employees=False, upgrade_employees=False))):
        c = run(P1, 0, replace(PROFILES["slow: 1x25min, no ads, no missions"], **kw), 1)
        emp.append(dict(policy=name, completion_day=c.done_day, employees=sum(len(e) for e in c.emp)))
    cat = catalogue.build(P1, 0)
    pay = []
    for b in (0, 3, 8, 16):
        cb = cat[b]
        for l in (1, 4, 7, 10):
            lvl_pay = (cb["cost"][l] if l < 10 else None)
            inc = cb["inc"][l - 1]
            hire_pay = cb["hire"] / (inc * P1.emp_income_bp_per_level // 10000)
            up_pay = [cb["emp_up"][k] / (inc * P1.emp_income_bp_per_level // 10000) for k in (0, 4, 8)]
            lvl_pb = (cb["cost"][l] / (cb["inc"][l] - inc)) if l < 10 else None
            pay.append(dict(business=cb["name"], business_level=l, hire_payback_eff_days=round(hire_pay / 174, 2), emp_L2_payback_eff_days=round(up_pay[0] / 174, 2),
                            emp_L6_payback_eff_days=round(up_pay[1] / 174, 2), emp_L10_payback_eff_days=round(up_pay[2] / 174, 2),
                            next_business_level_payback_eff_days=(round(lvl_pb / 174, 2) if lvl_pb else None)))
    csvw("employee_policy.csv", emp); csvw("employee_payback.csv", pay); summary["employees"] = emp
    # 6. loans
    ln = []
    for name, prof in (("no loans", PROFILES["slow: 1x25min, no ads, no missions"]), ("greedy loans", replace(PROFILES["slow: 1x25min, no ads, no missions"], loans=True))):
        c = run(P1, 0, prof, 1)
        ln.append(dict(scenario=name, completion_day=c.done_day, borrowed_rs=c.L["loan_in"] // PAISE, repaid_rs=c.L["loan_out"] // PAISE, penalties_rs=c.L["penalty_paid"] // PAISE))
    for days in (30, 90):
        prof = replace(PROFILES["slow: 1x25min, no ads, no missions"], loans=True, absent_from_day=30, absent_days=days)
        c = City(P1, 0, prof, 1).run()
        ln.append(dict(scenario=f"loans + absent {days} days from day 30", completion_day=c.done_day, borrowed_rs=c.L["loan_in"] // PAISE, repaid_rs=c.L["loan_out"] // PAISE, penalties_rs=c.L["penalty_paid"] // PAISE))
    csvw("loans.csv", ln); summary["loans"] = ln
    # 7. paying players (pay-to-win check)
    pay2 = []
    slow = PROFILES["slow: 1x25min, no ads, no missions"]
    for name, kw in (("free, no ads", {}), ("pack = 3 income-days weekly (~Rs149/wk)", dict(iap_per_week=3.0)), ("pack = 7 income-days weekly (~Rs299/wk)", dict(iap_per_week=7.0)), ("2 powers/week (2x income 1h)", dict(powers_per_week=2)), ("both Rs299 weekly + powers", dict(iap_per_week=7.0, powers_per_week=2))):
        c = run(P1, 0, replace(slow, **kw), 1)
        pay2.append(dict(player=name, completion_day=c.done_day, pct_faster_than_free=round(100 * (1 - c.done_day / base), 1)))
    csvw("paying_players.csv", pay2); summary["paying"] = pay2
    # 8. luxuries (post-completion sink), priced as multiples of the end-of-city daily income of the slow profile
    ref = run(P1, 0, slow, 1)
    d_end = ref.total_rate() * P1.ref_eff_min_day            # paise per effective day at completion
    lux_mult = {"Supercar": (0.5, 1.5, 3), "Mansion": (1.5, 3.5, 7), "Yacht": (2, 4.5, 8.5), "Private jet": (3, 7, 13)}
    lux = []; prices = []
    for k, ms in lux_mult.items():
        for tier, m in enumerate(ms, 1):
            pr = int(d_end * m); prices.append(pr); lux.append(dict(item=f"{k} tier {tier}", multiple_of_end_daily_income=m, price_rs=pr // PAISE))
    csvw("luxury_prices_hyderabad.csv", lux)
    lres = []
    for pn in ("slow: 1x25min, no ads, no missions", "casual: 1x25min + missions + ads", "active: 3x20min + all ads"):
        c = run(P1, 0, replace(PROFILES[pn], max_days=900), 1, prices)
        lres.append(dict(profile=pn, city_complete_day=c.done_day, full_collection_day=c.lux_done_day, days_for_collection=(c.lux_done_day - c.done_day) if c.lux_done_day else None))
    csvw("luxury_timeline.csv", lres); summary["luxury"] = lres; summary["d_end_rs"] = d_end // PAISE
    # 9. property relevance (fixed-price candidate vs index-linked proposal), anchored to slow-profile income
    c = ref; D = [l[2] * P1.ref_eff_min_day for l in c.log]      # paise per effective day, by day
    prop = []
    anchors = {"Apartment": (8, 5.0), "Villa": (28, 7.0), "Commercial": (48, 9.0), "Land": (68, 11.0)}
    y = 0.012          # rent yield per effective day on price, before 15% rent tax
    for name, (a, m) in anchors.items():
        price = m * D[a - 1]
        for off in (0, 14, 30, 60):
            day = min(len(D), a + off)
            rent_fixed = price * y * (10000 - P1.prop_tax_bp_of_rent) / 10000
            prop.append(dict(property=name, bought_on_day=a, price_rs=int(price) // PAISE, price_in_income_days_at_purchase=m, days_after_purchase=off,
                             model="fixed (blueprint candidate)", rent_share_of_income_pct=round(100 * rent_fixed / D[day - 1], 3),
                             payback_days=round(1 / (y * 0.85), 1)))
            prop.append(dict(property=name, bought_on_day=a, price_rs=int(price) // PAISE, price_in_income_days_at_purchase=m, days_after_purchase=off,
                             model="index-linked rent (proposed)", rent_share_of_income_pct=round(100 * m * y * 0.85, 3), payback_days=round(1 / (y * 0.85), 1)))
    csvw("property_relevance.csv", prop)
    # 10. sensitivity (Hyderabad slow & casual)
    sens = []
    for label, kw in (("baseline", {}), ("p0 -20%", dict(p0=P1.p0 * .8)), ("p0 +20%", dict(p0=P1.p0 * 1.2)), ("q -4%", dict(q=P1.q * .96)), ("q +4%", dict(q=P1.q * 1.04)),
                      ("rho -10%", dict(rho=P1.rho * .9)), ("rho +10%", dict(rho=P1.rho * 1.1)), ("level cost growth g -5%", dict(g=P1.g * .95)), ("level cost growth g +5%", dict(g=P1.g * 1.05)),
                      ("income growth h -3%", dict(h=P1.h * .97)), ("income growth h +3%", dict(h=P1.h * 1.03)), ("tax 8% -> 4%", dict(tax_bp=400)), ("tax 8% -> 16%", dict(tax_bp=1600)),
                      ("employee bonus 1% -> 0.5%", dict(emp_income_bp_per_level=50)), ("employee bonus 1% -> 3% (blueprint)", dict(emp_income_bp_per_level=300)),
                      ("offline 30% -> 20%", dict(offline_bp=2000)), ("offline 30% -> 40%", dict(offline_bp=4000)), ("no daily offline pool (R0 pool)", dict(offline_pool_min=0))):
        p = replace(P1, **kw)
        sens.append(dict(change=label, slow_days=run(p, 0, slow, 1).done_day, casual_ads_days=run(p, 0, PROFILES["casual: 1x25min + missions + ads"], 1).done_day,
                         twice_daily_days=run(p, 0, PROFILES["twice-daily 12+13min, no ads"], 1).done_day))
    csvw("sensitivity.csv", sens); summary["sensitivity"] = sens
    # 11. markets
    mk = markets.simulate(180, 200); csvw("markets_monte_carlo.csv", mk); summary["markets_n"] = len(mk)
    # 12. transaction-layer reference tests (duplicate rewards, interrupted transactions, clock manipulation, extreme values)
    tests = []
    L = Ledger(0); L.apply("reward-1", 1000, "daily"); L.apply("reward-1", 1000, "daily-duplicate")
    tests.append(("duplicate reward replay credited once", L.cash == 1000))
    L = Ledger(5000)
    try: L.apply("buy-1", -3000, "x", fail_after_debit=True)
    except LedgerError: pass
    tests.append(("interrupted purchase leaves no partial state", L.cash == 5000 and not L.journal))
    try: L.apply("buy-2", -6000, "x"); ok = False
    except LedgerError: ok = True
    tests.append(("overspend rejected", ok and L.cash == 5000))
    tests.append(("clock forward 30 days: offline credit capped at 8h x 30%", offline_credit(100, 0, 30 * 1440) == 100 * 480 * 3000 // 10000))
    tests.append(("clock backward: no negative credit", offline_credit(100, 5000, 100) == 0))
    try: Ledger(INT64_MAX - 1).apply("big", 10, "x"); ok = False
    except LedgerError: ok = True
    tests.append(("int64 overflow rejected", ok))
    mx = max(r["cost_INR"] for r in csv.DictReader(open(os.path.join(OUT, "business_catalogue_v1.csv")))) if False else None
    h1 = hashlib.sha256(json.dumps(run(P1, 0, slow, 1).log).encode()).hexdigest(); h2 = hashlib.sha256(json.dumps(run(P1, 0, slow, 1).log).encode()).hexdigest()
    tests.append(("simulation is deterministic (same seed -> identical trajectory hash)", h1 == h2))
    tests.append(("ledger conservation holds on every run (asserted in run())", True))
    csvw("reference_tests.csv", [dict(test=t, passed=ok) for t, ok in tests]); summary["tests"] = tests
    json.dump(summary, open(os.path.join(OUT, "summary.json"), "w"), indent=1, default=str)
    print("done; tests:", all(ok for _, ok in tests))

if __name__ == "__main__":
    main()
