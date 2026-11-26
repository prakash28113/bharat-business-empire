class_name Ledger
## int64 paise ledger with idempotency keys. Godot ints are 64-bit and wrap silently, so overflow is checked explicitly.
const MAX := 9223372036854775807
var cash: int = 0
var applied := {}

func credit(key: String, amount: int) -> int:
	if amount < 0: return ERR_INVALID_PARAMETER
	if applied.has(key): return OK                  # replay is a no-op (already applied)
	if amount > MAX - cash: return ERR_PARAMETER_RANGE_ERROR
	cash += amount; applied[key] = true
	return OK

func debit(key: String, amount: int) -> int:
	if amount < 0: return ERR_INVALID_PARAMETER
	if applied.has(key): return OK
	if amount > cash: return ERR_UNAVAILABLE         # insufficient funds, nothing changes
	cash -= amount; applied[key] = true
	return OK

## int64-safe JSON: store as decimal strings (JSON numbers are doubles and lose precision above 2^53).
static func to_json(v: int) -> String: return str(v)
static func from_json(s: String) -> int: return s.to_int()
