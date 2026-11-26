"""Event-driven single-city economy simulator at wall-minute resolution. Deterministic for a given (params, profile, seed)."""
import random
from dataclasses import dataclass, field
from typing import Optional, Tuple
from .params import *
from . import catalogue

@dataclass(frozen=True)
class Profile:
    name: str
    sessions: Tuple[Tuple[int, int], ...] = ((19 * 60, 25),)   # (start minute of day, online minutes)
    decide_every: int = 5                 # minutes between purchase decisions while online
    missions: bool = False
    ads_cash: int = 0                     # cash-ad claims per day (max 5)
    offline_ad: float = 0.0               # fraction of sessions using the offline "collect rest" ad
    tax_ad_waiver: bool = False
    hire_employees: bool = True
    upgrade_employees: bool = True
    pays_tax: bool = True
    careful_reserve: bool = True          # keep next-bill reserve before discretionary buys
    human_like: bool = True               # True: opens each new business as soon as affordable (players want new buildings); False: pure payback-ratio optimiser
    loans: bool = False
    powers_per_week: int = 0              # 2x income for 60 min
    iap_per_week: float = 0.0             # cash pack = N income-days of conservative income
    absent_from_day: Optional[int] = None # stop playing from this day...
    absent_days: int = 0                  # ...for this many days
    ignore_tax_from: Optional[int] = None # play normally but do not pay tax from this day...
    ignore_tax_days: int = 0              # ...for this many days
    property: bool = False                # buys/improves property when it is the best ratio
    random_buy: float = 0.0               # probability a purchase is a random affordable option (inexperienced / poor decisions)
    skip_tax_prob: float = 0.0            # probability the player forgets to pay on a given session
    deliberate_default: bool = False      # never pays; asks for restructuring only once suspended (exploit test)
    reserve_frac: float = 1.0             # fraction of the next bills kept in reserve (0 reckless, 2 very conservative)
    max_days: int = 400
    start_cash_rs: Optional[int] = None

class City:
    def __init__(self, p: Params, city: int, prof: Profile, seed: int = 1, luxury_prices=None):
        self.p, self.cityi, self.prof = p, city, prof
        self.rng = random.Random(seed * 1000003 + city)
        self.cat = catalogue.build(p, city)
        self.n = len(self.cat)
        sc = prof.start_cash_rs if prof.start_cash_rs is not None else round_half_up(p.start_cash_rs * (p.city_cost_factor ** city))
        self.cash = sc * PAISE
        self.lvl = [0] * self.n
        self.pend = [None] * self.n                 # (new_level, done_minute)
        self.emp = [[] for _ in range(self.n)]
        self.licensed = set()
        self.taxable = [0] * self.n
        self.bills = []                              # dicts: b, issued, principal, paid, waived
        self.susp = [False] * self.n
        self.loans = []                              # dicts: principal, interest, left, per, next_due, missed, slot, biz
        self.boost_until = -1
        self.relief_last = -10**9
        self.restr_last = -10**9
        self.n_susp = 0
        self.arr = [0] * self.n                       # restructured tax principal still owed per business
        self.props = []                               # dicts: tier, level, last
        self.prop_value = 0
        self.t = 0
        self.last_end = 0
        # ledger totals (paise) for conservation checks
        self.L = dict(income=0, spent=0, tax_paid=0, penalty_paid=0, relief=0, mission=0, ad=0, iap=0, loan_in=0, loan_out=0, waived=0, rent=0, prop_tax=0, prop_spent=0)
        self.log = []                                # daily rows
        self.done_day = None
        self.first_day_buys = 0; self.first_hour_buys = 0; self.first_session_buys = 0
        self.susp_minutes = 0
        self.day = 0; self.pool_day = -1; self.pool_used = 0; self.ad_day = -1; self.ad_used = 0
        self.invested = 0; self.plog = []; self.lux = sorted(luxury_prices or []); self.lux_bought = 0; self.lux_done_day = None; self.lux_spent = 0

    # ---------- derived values ----------
    def rate(self, b):
        if self.susp[b] or self.lvl[b] == 0: return 0
        base = self.cat[b]["inc"][self.lvl[b] - 1]
        bonus = self.p.emp_income_bp_per_level * sum(self.emp[b])
        return base * (10000 + bonus) // 10000
    def total_rate(self): return sum(self.rate(b) for b in range(self.n))
    def next_unlock_cost(self):
        for b in range(self.n):
            if self.lvl[b] == 0 and self.pend[b] is None: return self.cat[b]["cost"][0]
        return 10 ** 15
    def owing(self, bill, now):
        p = self.p
        if bill["paid"]: return 0
        days = max(0, (now - (bill["issued"] + p.grace_min)) // DAY)
        pen = 0 if bill["waived"] else bill["principal"] * min(p.penalty_cap_bp, p.penalty_bp_per_day * days) // 10000
        return bill["principal"] + pen
    def suspend_time(self, bill): return bill["issued"] + self.p.grace_min + self.p.suspend_after_grace_min
    def net_worth(self):
        """cash + capitalised business investment (level costs) - unpaid tax (incl. penalty) - loans. Luxuries, employees and licences excluded."""
        return self.cash + self.invested + self.prop_value - sum(self.owing(x, self.t) for x in self.bills if not x["paid"]) - sum(self.arr) - sum(ln["left"] for ln in self.loans)

    # ---------- time advance ----------
    def _next_event(self, t0, t1):
        ev = t1; kind = None
        for b in range(self.n):
            pe = self.pend[b]
            if pe and pe[1] < ev: ev, kind = max(pe[1], t0), ("done", b)
        for x in self.bills:
            if not x["paid"]:
                st = self.suspend_time(x)
                if t0 <= st < ev and not self.susp[x["b"]]: ev, kind = st, ("susp", x["b"])
        wk = (t0 // self.p.tax_cycle_min + 1) * self.p.tax_cycle_min
        if wk < ev: ev, kind = wk, ("week", None)
        if 0 <= self.boost_until < ev and self.boost_until > t0: ev, kind = self.boost_until, ("boost", None)
        return ev, kind

    def _event(self, kind, b, t):
        if kind == "done":
            nl, _ = self.pend[b]; self.lvl[b] = nl; self.pend[b] = None
            if nl == 10 and all(l == 10 for l in self.lvl) and self.done_day is None: self.done_day = t // DAY + 1
        elif kind == "susp": self.susp[b] = True; self.n_susp += 1
        elif kind == "week":
            for i in range(self.n):
                pr = self.taxable[i] * self.p.tax_bp // 10000
                if pr > 0: self.bills.append(dict(b=i, issued=t, principal=pr, paid=False, waived=False))
                self.taxable[i] = 0

    def advance(self, t0, t1, factor_bp):
        """Credit income over [t0,t1) at factor_bp of the full rate, processing events (construction, suspension, tax cycle)."""
        while t0 < t1:
            ev, kind = self._next_event(t0, t1)
            if ev > t0 and factor_bp:
                mult = 2 if (self.boost_until > t0) else 1
                dur = ev - t0
                for b in range(self.n):
                    r = self.rate(b)
                    if r:
                        c = r * dur * factor_bp * mult // 10000
                        g = 0
                        if self.arr[b] > 0:
                            g = min(self.arr[b], c * self.p.restructure_garnish_bp // 10000)
                            self.arr[b] -= g; self.L["tax_paid"] += g
                        self.cash += c - g; self.taxable[b] += c; self.L["income"] += c
            t0 = ev
            if kind:
                if kind[0] == "done": self._event("done", kind[1], t0)
                elif kind[0] == "susp": self._event("susp", kind[1], t0)
                elif kind[0] == "week": self._event("week", None, t0)
                # boost: just a breakpoint
            else: break
        self.t = t1


    # ---------- property ----------
    def prop_price(self, tier): return round_half_up(self.p.prop_price_rs * (self.p.prop_tier_ratio ** tier) * (self.p.city_cost_factor ** self.cityi)) * PAISE
    def prop_unlocked(self, tier): return self.lvl[min(3 * tier + 2, self.n - 1)] >= 1
    def prop_rent_day(self, pr):
        base = self.prop_price(pr["tier"]) * self.p.prop_yield_bp_day // 10000
        return base * (10000 + pr["level"] * self.p.prop_improve_yield_bp) // 10000
    def collect_rent(self, now):
        for pr in self.props:
            m = min(now - pr["last"], self.p.prop_collect_cap_min)
            if m > 0:
                gross = self.prop_rent_day(pr) * m // DAY
                tax = gross * self.p.prop_tax_bp_of_rent // 10000
                self.cash += gross - tax; self.L["rent"] += gross; self.L["prop_tax"] += tax
            pr["last"] = now

    # ---------- purchases ----------
    def _reserve(self):
        if not self.prof.careful_reserve: return 0
        r = sum(self.owing(x, self.t) for x in self.bills if not x["paid"])
        r += sum(self.taxable) * self.p.tax_bp // 10000
        r += sum(ln["per"] for ln in self.loans if ln["left"] > 0)
        return int(r * self.prof.reserve_frac)

    def _options(self):
        opts = []; p = self.p
        for b in range(self.n):
            cb = self.cat[b]
            if self.susp[b] or self.pend[b] is not None: continue
            l = self.lvl[b]
            if l < 10:
                if l == 0 and b and self.lvl[b - 1] < p.unlock_prev_level: continue
                n = l + 1; cost = cb["cost"][n - 1]
                need_lic = b not in self.licensed and ((b == 0 and n >= 6) or (b > 0 and n >= 3))
                fee = cb["license"] if need_lic else 0
                old = self.rate(b)
                bonus = p.emp_income_bp_per_level * sum(self.emp[b])
                newrate = cb["inc"][n - 1] * (10000 + bonus) // 10000
                gain = newrate - old
                opts.append((gain / (cost + fee), "lvl", b, n, cost + fee, fee))
            if self.lvl[b] >= 1:
                slots = cb["slots"][self.lvl[b] - 1]
                e = self.emp[b]
                if self.prof.hire_employees and len(e) < slots:
                    cost = cb["hire"]; gain = cb["inc"][self.lvl[b] - 1] * p.emp_income_bp_per_level // 10000 * 1
                    opts.append((gain / cost, "hire", b, 0, cost, 0))
                if self.prof.upgrade_employees:
                    for k, lv in enumerate(e):
                        if lv < p.emp_max_level:
                            cost = cb["emp_up"][lv - 1]; gain = cb["inc"][self.lvl[b] - 1] * p.emp_income_bp_per_level // 10000
                            opts.append((gain / cost, "emp", b, k, cost, 0)); break   # one per business: lowest-index upgradeable
        if self.prof.property:
            eff = self.p.ref_eff_min_day
            for t in range(self.p.prop_tiers):
                if not self.prop_unlocked(t): continue
                price = self.prop_price(t)
                owned = [pr for pr in self.props if pr["tier"] == t]
                net = lambda pr: self.prop_rent_day(pr) * (10000 - self.p.prop_tax_bp_of_rent) // 10000
                if len(owned) < self.p.prop_slots_per_tier:
                    base = dict(tier=t, level=0)
                    opts.append((net(base) / eff / price, "prop", t, 0, price, 0))
                for k, pr in enumerate(owned):
                    if pr["level"] < self.p.prop_improve_levels:
                        c = price * self.p.prop_improve_cost_bp // 10000
                        gain = (price * self.p.prop_yield_bp_day // 10000) * self.p.prop_improve_yield_bp // 10000 * (10000 - self.p.prop_tax_bp_of_rent) // 10000
                        opts.append((gain / eff / c, "pimp", t, k, c, 0))
        return opts

    def decide(self, now, counters=None):
        bought = 0
        while True:
            res = self._reserve(); allopts = self._options()
            opts = [o for o in allopts if self.cash >= o[4] + res]
            if self.prof.human_like and any(o[1] == "lvl" and self.lvl[o[2]] == 0 for o in allopts):
                opts = [o for o in opts if o[1] == "lvl"]          # a new building is available: save for it instead of buying staff
            if not opts: break
            if self.prof.random_buy and self.rng.random() < self.prof.random_buy:
                pick = self.rng.choice(opts)                        # inexperienced / poor decision: any affordable option
            elif self.prof.human_like:
                new = [o for o in opts if o[1] == "lvl" and self.lvl[o[2]] == 0]
                lv = [o for o in opts if o[1] in ("lvl", "prop", "pimp")]
                pool = new if new else (lv if lv else opts)       # new building first, then level-ups/property, then staff
                pick = max(pool, key=lambda o: (-o[2] if new else o[0], -o[2]))
            else:
                pick = max(opts, key=lambda o: (o[0], -o[2]))
            _, kind, b, x, cost, fee = pick
            self.cash -= cost; self.L["spent"] += cost; bought += 1
            if now < 3 * DAY: self.plog.append((now, kind, b))
            if kind in ("prop", "pimp"):
                self.L["prop_spent"] += cost; self.prop_value += cost
                if kind == "prop": self.props.append(dict(tier=b, level=0, last=now))
                else: [pr for pr in self.props if pr["tier"] == b][x]["level"] += 1
                continue
            if kind == "lvl":
                self.invested += cost - fee
                if fee: self.licensed.add(b)
                bm = self.cat[b]["build"][x - 1]
                if bm: self.pend[b] = (x, now + bm)
                else:
                    self.lvl[b] = x
                    if x == 10 and all(l == 10 for l in self.lvl) and self.done_day is None and all(pp is None for pp in self.pend): self.done_day = now // DAY + 1
            elif kind == "hire": self.emp[b].append(1)
            else: self.emp[b][x] += 1
        # post-completion sink: luxuries (no income, not in net worth)
        while self.lux and self.lux_bought < len(self.lux) and self.done_day is not None and self.cash >= self.lux[self.lux_bought] + self._reserve():
            c = self.lux[self.lux_bought]; self.cash -= c; self.lux_spent += c; self.lux_bought += 1
            if self.lux_bought == len(self.lux): self.lux_done_day = now // DAY + 1
        return bought

    # ---------- tax and loans ----------
    def pay_taxes(self, now):
        if not self.prof.pays_tax: return
        pr = self.prof
        if pr.skip_tax_prob and self.rng.random() < pr.skip_tax_prob: return
        if pr.deliberate_default:
            # exploit probe: never pays voluntarily; uses whatever recovery the rules offer once suspended
            sb = [x for x in self.bills if not x["paid"] and self.susp[x["b"]]]
            if self.p.recovery_mode == "grant" and sb and now - self.relief_last >= self.p.relief_cooldown_min:
                need = sum(self.owing(x, now) for x in sb) if self.p.relief_scope == "all" else min(self.owing(x, now) for x in sb)
                g = need; self.cash += g; self.L["relief"] += g; self.relief_last = now
                for x in sorted(sb, key=lambda x: self.owing(x, now)):
                    o = self.owing(x, now)
                    if self.cash >= o:
                        self.cash -= o; x["paid"] = True; self.L["tax_paid"] += x["principal"]; self.L["penalty_paid"] += o - x["principal"]
                for b in range(self.n):
                    if self.susp[b] and not any((not x["paid"]) and x["b"] == b and now >= self.suspend_time(x) for x in self.bills): self.susp[b] = False
            self._restructure(now); return
        if pr.ignore_tax_from is not None and pr.ignore_tax_from <= now // DAY < pr.ignore_tax_from + pr.ignore_tax_days: return
        if self.prof.tax_ad_waiver:
            n = 0
            for x in sorted((x for x in self.bills if not x["paid"] and not x["waived"]), key=lambda x: x["issued"]):
                if now > x["issued"] + self.p.grace_min and n < 2:
                    pen = self.owing(x, now) - x["principal"]
                    if pen > 0: x["waived"] = True; self.L["waived"] += pen; n += 1
        open_bills = sorted((x for x in self.bills if not x["paid"]), key=lambda x: self.owing(x, now))
        # free recovery (relief): if any business is suspended and cash cannot reopen the cheapest, grant the shortfall (cooldown)
        susp_bills = [x for x in open_bills if self.susp[x["b"]]]
        if self.p.recovery_mode == "grant" and susp_bills and now - self.relief_last >= self.p.relief_cooldown_min:
            need = sum(self.owing(x, now) for x in susp_bills) if self.p.relief_scope == "all" else min(self.owing(x, now) for x in susp_bills)
            if self.cash < need:
                g = need - self.cash; self.cash += g; self.L["relief"] += g; self.relief_last = now
        for x in open_bills:
            o = self.owing(x, now)
            if self.cash >= o:
                self.cash -= o; x["paid"] = True; self.L["tax_paid"] += x["principal"]; self.L["penalty_paid"] += o - x["principal"]
        if self.p.recovery_mode == "restructure": self._restructure(now)
        for b in range(self.n):
            if self.susp[b] and not any((not x["paid"]) and x["b"] == b and now >= self.suspend_time(x) for x in self.bills): self.susp[b] = False

    def _restructure(self, now):
        """Recovery arrangement (free): for suspended businesses whose bill cannot be paid now, forgive the penalty, move the principal to an
        arrangement repaid from 50% of that business's own income, and reopen it. No cash is created. Cooldown applies to the account."""
        if self.p.recovery_mode != "restructure" or now - self.restr_last < self.p.restructure_cooldown_min: return
        todo = [x for x in self.bills if not x["paid"] and self.susp[x["b"]]]
        if not todo: return
        for x in todo:
            pen = self.owing(x, now) - x["principal"]
            if pen > 0: self.L["waived"] += pen
            self.arr[x["b"]] += x["principal"]; x["paid"] = True; x["restructured"] = True
        for b in {x["b"] for x in todo}: self.susp[b] = False
        self.restr_last = now

    def loan_limit(self):
        """Total principal <= loan_limit_eff_days x conservative daily income net of tax (174 effective minutes/day)."""
        p = self.p
        daily = self.total_rate() * p.ref_eff_min_day * (10000 - p.tax_bp) // 10000
        return max(0, daily * p.loan_limit_eff_days)

    def loan_cycle(self, now):
        p = self.p
        for ln in self.loans:
            while ln["left"] > 0 and now >= ln["next_due"]:
                late_days = max(0, (now - ln["next_due"] - p.grace_min) // DAY)
                pen = ln["per"] * min(p.penalty_cap_bp, p.penalty_bp_per_day * late_days) // 10000
                if self.cash >= ln["per"] + pen:
                    self.cash -= ln["per"] + pen; ln["left"] -= ln["per"]; ln["next_due"] += WEEK; self.L["loan_out"] += ln["per"]; self.L["penalty_paid"] += pen
                else: break
            overdue = 0
            if ln["left"] > 0 and now >= ln["next_due"] + p.grace_min:
                overdue = min(ln["left"] // ln["per"] if ln["per"] else 0, (now - ln["next_due"] - p.grace_min) // WEEK + 1)
            ln["susp"] = overdue >= 3
        # linked suspension: highest-income business stays suspended while a loan has 3 missed installments
        if any(ln.get("susp") for ln in self.loans):
            tgt = max(range(self.n), key=lambda b: self.cat[b]["inc"][max(0, self.lvl[b] - 1)] if self.lvl[b] else -1)
            if self.lvl[tgt]: self.susp[tgt] = True
        self.loans = [ln for ln in self.loans if ln["left"] > 0]
        if self.prof.loans and len(self.loans) < p.loan_slots and self.t // DAY % 7 == 0:
            outstanding = sum(ln["principal"] for ln in self.loans)
            room = self.loan_limit() - outstanding
            if room > self.cat[0]["cost"][0]:
                slot = len(self.loans); tot = room + room * p.loan_interest_bp[slot] // 10000
                per = tot // p.loan_installments
                self.cash += room; self.L["loan_in"] += room
                self.loans.append(dict(principal=room, left=per * p.loan_installments, per=per, next_due=now + WEEK))

    # ---------- main loop ----------
    def run(self, until_day=None):
        p, prof = self.p, self.prof
        day = self.day
        limit = prof.max_days if until_day is None else until_day
        while day < limit and (self.done_day is None or (self.lux and self.lux_bought < len(self.lux))):
            absent = prof.absent_from_day is not None and prof.absent_from_day <= day < prof.absent_from_day + prof.absent_days
            if not absent:
                for si, (sm, om) in enumerate(prof.sessions):
                    t = day * DAY + sm
                    if t < self.last_end: continue
                    # offline credit for the gap since last session
                    gap = t - self.last_end
                    if self.ad_day != day: self.ad_day, self.ad_used = day, 0
                    use_ad = prof.offline_ad > 0 and self.ad_used < p.offline_ad_max_per_day and self.rng.random() < prof.offline_ad
                    if use_ad: self.ad_used += 1
                    f = p.offline_ad_bp if use_ad else p.offline_bp
                    w = min(gap, p.offline_cap_min)
                    if p.offline_pool_min:
                        if self.pool_day != day: self.pool_day, self.pool_used = day, 0
                        w = max(0, min(w, p.offline_pool_min - self.pool_used)); self.pool_used += w
                    self.advance(self.last_end, self.last_end + w, f)
                    self.advance(self.last_end + w, t, 0)
                    self.t = t
                    first_session_of_day = si == 0
                    self.pay_taxes(t)
                    self.collect_rent(t)
                    if first_session_of_day:
                        if prof.missions:
                            pm = self.rng.randint(p.mission_min_lo, p.mission_min_hi)
                            r = min(self.total_rate() * pm, self.next_unlock_cost()); self.cash += r; self.L["mission"] += r
                        for _ in range(prof.ads_cash):
                            r = min(self.total_rate() * p.ad_cash_minutes, self.next_unlock_cost() * p.ad_cash_cap_bp // 10000)
                            self.cash += r; self.L["ad"] += r
                    if prof.powers_per_week and (day % max(1, 7 // prof.powers_per_week) == 0) and first_session_of_day: self.boost_until = t + 60
                    if prof.iap_per_week and first_session_of_day and day % 7 == 0:
                        r = min(int(self.total_rate() * p.ref_eff_min_day * prof.iap_per_week), self.next_unlock_cost() * 25 // 100)
                        self.cash += r; self.L["iap"] += r
                    self.loan_cycle(t)
                    nb = self.decide(t)
                    if day == 0 and si == 0: self.first_session_buys += nb
                    for m in range(1, om + 1):
                        self.advance(t + m - 1, t + m, 10000)
                        if m % prof.decide_every == 0 or m == om:
                            nb = self.decide(t + m)
                            if day == 0 and si == 0: self.first_session_buys += nb
                            if day == 0 and t + m < 60 + sm: self.first_hour_buys += nb
                    self.last_end = t + om
                    self.t = self.last_end
            else:
                pass
            day += 1
            self.log.append((day, self.cash, self.total_rate(), sum(self.lvl), sum(len(e) for e in self.emp), sum(1 for s in self.susp if s), self.net_worth()))
            self.day = day
        # settle the final partial offline window so pending constructions complete
        if self.done_day is None:
            pass
        return self
