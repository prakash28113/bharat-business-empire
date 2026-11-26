"""Builds the 10-level business catalogue for one city (integer paise)."""
import csv
from .params import *

def build(p: Params, city: int):
    """Returns list of 17 dicts with per-level arrays (index 0 = level 1)."""
    names = BUSINESSES[city]
    scale = p.city_payback_scale[city]
    out = []
    for i, name in enumerate(names):
        b_rs = round_half_up(p.first_cost_rs * (p.city_cost_factor ** city) * (p.rho ** i))   # L1 cost, whole rupees
        payback_min = p.p0 * scale * (p.q ** i) * (p.starter_ramp[i] if i < len(p.starter_ramp) else 1.0)   # L1 payback, income-minutes
        inc1 = b_rs * PAISE / payback_min                                                    # paise per effective minute (exact)
        cost, inc = [], []
        for l in range(1, 11):
            c = b_rs if l == 1 else round_half_up(b_rs * p.l2_cost_frac * (p.g ** (l - 2)))
            if i == 0 and 2 <= l <= 5 and p.starter_discount_bp: c = max(1, round_half_up(c * (10000 - p.starter_discount_bp) / 10000))
            cost.append(c * PAISE)
            v = inc1 * (p.h ** (l - 1))
            if l == 10:
                v = v * (10000 + p.prestige_bonus_bp) / 10000
            inc.append(int(v))   # floor to paise
        cons = {1: 0, 5: 0, 10: 0}
        cm = min(p.construction_cap_min, p.construction_base_min + p.construction_step_min * i)
        build_min = [cm if l in (1, 5, 10) else 0 for l in range(1, 11)]
        slots = [1 + (l - 1) // 3 for l in range(1, 11)]
        lic_rs = round_half_up(b_rs * p.license_frac_bp / 10000)
        out.append(dict(city=city, idx=i, name=name, cost=cost, inc=inc, build=build_min, slots=slots,
                        license=lic_rs * PAISE, base_rs=b_rs,
                        hire=round_half_up(b_rs * p.emp_hire_frac_bp / 10000) * PAISE,
                        emp_up=[max(1, round_half_up(b_rs * p.emp_up_frac_bp / 10000 * (p.emp_g ** (k - 2)))) * PAISE for k in range(2, p.emp_max_level + 1)]))
    return out

def write_csv(path, p: Params):
    with open(path, "w", newline="") as f:
        w = csv.writer(f)
        w.writerow(["city", "business_index", "business", "level", "cost_INR", "income_paise_per_min", "construction_minutes", "employee_slots", "license_INR", "unlock_previous_level"])
        for city in range(4):
            for b in build(p, city):
                for l in range(10):
                    w.writerow([CITY_NAMES[city], b["idx"], b["name"], l + 1, b["cost"][l] // PAISE, b["inc"][l], b["build"][l], b["slots"][l], b["license"] // PAISE, p.unlock_prev_level if b["idx"] else 0])
