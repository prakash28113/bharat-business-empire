"""Calibrates per-city payback scale so the SLOW profile (1 session x 25 min/day, no ads, no missions) hits the upper edge of the target band."""
import json, sys
from dataclasses import replace
from .params import *
from .engine import City, Profile

TARGET_SLOW_DAYS = (88, 118, 148, 178)     # upper end of 60-90 / 90-120 / 120-150 / 150-180 bands

def slow_days(p, city):
    return City(p, city, Profile("slow"), 1).run().done_day or 9999

def calibrate(p0: Params):
    scales = list(p0.city_payback_scale)
    for c in range(4):
        lo, hi = 0.3, 6.0
        for _ in range(18):
            mid = (lo + hi) / 2
            sc = list(scales); sc[c] = mid
            d = slow_days(replace(p0, city_payback_scale=tuple(sc)), c)
            if d > TARGET_SLOW_DAYS[c]: hi = mid
            else: lo = mid
        scales[c] = round(lo, 4)
    return tuple(scales)

if __name__ == "__main__":
    sc = calibrate(Params())
    p = replace(Params(), city_payback_scale=sc)
    print(json.dumps({"city_payback_scale": sc, "slow_days": [slow_days(p, c) for c in range(4)]}))
