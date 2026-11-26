"""Reference model of the transaction layer (spec for the engine port). Integer paise, idempotent, atomic, monotonic-time offline credit."""
INT64_MAX = 2**63 - 1

class LedgerError(Exception): pass

class Ledger:
    def __init__(self, cash=0):
        self.cash = cash; self.applied = {}; self.journal = []
    def apply(self, key, delta, reason, fail_after_debit=False):
        """Atomic: all effects or none. Same key twice returns the first result and changes nothing (duplicate reward/purchase replay)."""
        if key in self.applied: return self.applied[key]
        new = self.cash + delta
        if new < 0: raise LedgerError("insufficient funds")
        if abs(new) > INT64_MAX: raise LedgerError("overflow")
        staged = (new, (key, delta, reason))
        if fail_after_debit: raise LedgerError("interrupted before commit")      # nothing was applied
        self.cash = staged[0]; self.journal.append(staged[1]); self.applied[key] = True
        return True

def offline_credit(rate_paise_per_min, last_mono_min, now_mono_min, cap_min=480, bp=3000):
    """Offline credit uses a MONOTONIC elapsed counter, never the wall clock; negative or absurd deltas are clamped."""
    d = max(0, min(cap_min, now_mono_min - last_mono_min))
    return rate_paise_per_min * d * bp // 10000
