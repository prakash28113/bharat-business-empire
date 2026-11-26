"""All tunable economy parameters in one place. Money is integer paise (1 rupee = 100 paise).

ROUNDING RULES (normative):
  * catalogue costs: rounded half-up to whole rupees, then stored as paise
  * income per minute: stored as integer paise per effective minute (floor of exact value)
  * every credit/debit is floored to whole paise at the moment it is applied; no fractional paise are carried
  * percentages are applied in basis points (1% = 100 bp) with integer floor division
"""
from dataclasses import dataclass, field
from typing import Tuple

MIN = 1
HOUR = 60
DAY = 1440
WEEK = 7 * DAY
PAISE = 100

def rupees(x):  # whole rupees -> paise
    return int(x) * PAISE

def round_half_up(x):
    return int(x + 0.5)

CITY_NAMES = ("Hyderabad", "Mumbai", "Bangalore", "Delhi")
BUSINESSES = {
 0: "Chai Stall|Vegetable Shop|Kirana Store|Restaurant|Clothing Store|Salon|Gym|Pharmacy|Hotel|Cinema|Shopping Mall|Hospital|Factory|IT Company|Bank|Pharma Lab|EV Manufacturing".split("|"),
 1: "Vada Pav Stall|Pav Bhaji Shop|Fish Market|Laundry Service|Tailoring Shop|Street Fashion Outlet|Jewellery Shop|Seafood Restaurant|Travel Agency|Event Management Company|Advertising Agency|Film Production Studio|Diamond Processing Centre|Shipping Company|Insurance Company|Stock Brokerage Firm|Container Port".split("|"),
 2: "Filter Coffee Stall|Dosa Corner|Organic Food Store|Bookshop|Computer Repair Centre|Pet Care Centre|Gaming Cafe|Co-working Space|Cloud Kitchen|Digital Marketing Agency|Online Education Company|Biotechnology Research Centre|Robotics Company|Cybersecurity Company|AI Research Company|Cloud Data Centre|Semiconductor Manufacturing Plant".split("|"),
 3: "Chole Bhature Stall|Paratha Shop|Sweet Shop|Stationery Shop|Spice Shop|Furniture Store|Handicrafts Showroom|Wedding Hall|Wholesale Market|Automobile Service Centre|Printing and Publishing House|Textile Manufacturing Company|Logistics and Warehousing Company|Construction Company|Solar Energy Company|International Export Company|Airline Company".split("|"),
}

@dataclass(frozen=True)
class Params:
    # --- catalogue shape ---
    start_cash_rs: int = 4000            # x 1.5^city (raised from the blueprint's 2,000 so the second business opens inside the first session)
    first_cost_rs: int = 1000            # Chai L1 cost, x 1.5^city
    city_cost_factor: float = 1.5
    rho: float = 2.0                     # cost ratio between consecutive businesses
    p0: float = 71.0                     # L1 payback of the first business, in income-minutes (calibrated)
    q: float = 1.30                      # payback ratio between consecutive businesses (calibrated)
    city_payback_scale: Tuple[float, ...] = (1.0113, 1.3672, 1.719, 2.0839)   # calibrated: slow profile finishes in 89/119/149/178 days
    g: float = 1.32                      # level cost growth
    h: float = 1.24                      # level income growth
    l2_cost_frac: float = 0.32           # level-2 cost as fraction of L1 cost
    prestige_bonus_bp: int = 1500        # +15% income at level 10 (approved)
    license_frac_bp: int = 1500          # licence = 15% of L1 cost (candidate)
    construction_base_min: int = 2       # L1/L5/L10 build minutes = min(cap, base + step*i)
    construction_step_min: int = 3
    construction_cap_min: int = 120
    unlock_prev_level: int = 5           # next business unlocks at previous level 5 (approved)
    starter_ramp: Tuple[float, ...] = ()  # payback multipliers for the first businesses (faster early income); () = off
    starter_discount_bp: int = 5000         # discount on levels 2..5 of the FIRST business only (first-session pacing)
    # --- employees (REBALANCED; blueprint had 3% x level, +120% at L10) ---
    emp_hire_frac_bp: int = 800          # hire = 8% of L1 cost
    emp_up_frac_bp: int = 200            # level-up base = 2% of L1 cost x emp_g^(k-2)
    emp_g: float = 1.30
    emp_income_bp_per_level: int = 100   # +1% of current business income per employee level
    emp_max_level: int = 10
    # --- time ---
    offline_bp: int = 3000               # 30% offline efficiency (approved)
    offline_cap_min: int = 480           # 8 h per absence
    offline_ad_bp: int = 4500            # R1 (recommended): ad lifts offline credit to 45%. R0 (approved as written): 10000
    offline_ad_max_per_day: int = 1      # R1: one per day. R0: unlimited
    offline_pool_min: int = 480          # R1: at most 8 h of offline credit per calendar day. R0: 0 = no daily pool
    # --- taxes (REVISED baseline) ---
    tax_bp: int = 800                    # business tax = 8% of income credited in the 7-day cycle (candidate rate)
    tax_cycle_min: int = WEEK
    grace_min: int = 72 * HOUR           # no penalty for 72 h after the bill is issued
    penalty_bp_per_day: int = 100        # 1% simple per day of the ORIGINAL bill, after grace
    penalty_cap_bp: int = 2500           # max 25% of original
    suspend_after_grace_min: int = 72 * HOUR   # CANDIDATE: suspension starts 72 h after grace ends (owner to confirm)
    relief_cooldown_min: int = 14 * DAY  # free relief at most once per 14 days
    relief_scope: str = "all"             # legacy grant modes: 'all' / 'cheapest' (Phase 1, rejected: 44 days or exploitable)
    recovery_mode: str = "restructure"    # 'none' | 'grant' (legacy relief_scope) | 'restructure' (penalties forgiven, principal repaid from the reopened business's own income)
    restructure_garnish_bp: int = 5000    # share of a reopened business's income diverted to repay its restructured principal
    restructure_cooldown_min: int = 14 * DAY
    # --- property (tiers; rent is a fixed yield on price, NOT linked to total income) ---
    prop_tiers: int = 5
    prop_price_rs: float = 8000.0         # tier-0 price, x 8^tier, x city_cost_factor^city
    prop_tier_ratio: float = 8.0
    prop_slots_per_tier: int = 2
    prop_yield_bp_day: int = 400          # gross rent per day as bp of price (4%; ~3.4% after 15% rent tax; base payback ~29 days)
    prop_improve_levels: int = 3
    prop_improve_cost_bp: int = 3500      # each improvement costs 35% of price
    prop_improve_yield_bp: int = 2500     # each improvement raises rent 25% of base
    prop_collect_cap_min: int = 3 * DAY   # rent stored up to 3 days (helps infrequent players, bounded)
    # --- loans (candidate) ---
    loan_slots: int = 3
    loan_interest_bp: Tuple[int, ...] = (500, 800, 1200)
    loan_installments: int = 4           # weekly
    loan_limit_eff_days: int = 3         # total principal <= 3 days of conservative net earnings
    # --- rewards (candidate) ---
    mission_min_lo: int = 8
    mission_min_hi: int = 20
    ad_cash_per_day: int = 3
    ad_cash_minutes: int = 5
    ad_cash_cap_bp: int = 1000           # capped at 10% of the next unlock cost
    # --- property (anchored to the reference economy; see calibrate) ---
    prop_tax_bp_of_rent: int = 1500      # 15% of rent income
    prop_unlock_business: int = 3         # tier t unlocks when business index 3t+3-? is open (see engine)
    # --- reference effective minutes in a "casual day" for conservative estimates ---
    ref_eff_min_day: int = 174

def rules_r0(p: "Params") -> "Params":
    """Rules exactly as written in the blueprint (offline ad restores to 100%, unlimited, no daily pool, 5 cash ads x10 min, missions 10-30)."""
    from dataclasses import replace
    return replace(p, offline_ad_bp=10000, offline_ad_max_per_day=99, offline_pool_min=0, ad_cash_per_day=5, ad_cash_minutes=10, mission_min_lo=10, mission_min_hi=30)
