class_name Iso
## 2:1 isometric helpers. Grid cell (gx, gy) is a unit square; screen = ((gx-gy)*64, (gx+gy)*32).
const TW := 128.0
const TH := 64.0

static func to_screen(gx: float, gy: float) -> Vector2:
	return Vector2((gx - gy) * TW * 0.5, (gx + gy) * TH * 0.5)

static func to_grid(p: Vector2) -> Vector2:
	var x := p.x / (TW * 0.5)
	var y := p.y / (TH * 0.5)
	return Vector2((x + y) * 0.5, (y - x) * 0.5)

## Draw order for two non-overlapping grid footprints: -1 = a must be drawn first (a is behind b), 1 = b first, 0 = either order is fine.
static func order(a: Rect2, b: Rect2) -> int:
	var a_behind := a.end.x <= b.position.x or a.end.y <= b.position.y
	var b_behind := b.end.x <= a.position.x or b.end.y <= a.position.y
	if a_behind and not b_behind: return -1
	if b_behind and not a_behind: return 1
	return 0

