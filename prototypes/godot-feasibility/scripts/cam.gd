extends Camera2D
## Pan (1 finger), pinch zoom (2 fingers) keeping the pinch midpoint fixed, inertia, bounds. Pure maths in static funcs so it can be unit tested.
var touches := {}
var zoom_min := 0.5
var zoom_max := 2.5
var bounds := Rect2(-2600, -300, 5200, 3000)
var vel := Vector2.ZERO
var viewport_size := Vector2(1080, 1920)

static func screen_to_world(pos: Vector2, z: float, vp: Vector2, s: Vector2) -> Vector2:
	return pos + (s - vp * 0.5) / z

static func pinch(pos: Vector2, z: float, vp: Vector2, a0: Vector2, b0: Vector2, a1: Vector2, b1: Vector2, zmin: float, zmax: float) -> Dictionary:
	var d0 := a0.distance_to(b0)
	if d0 < 1.0: return {"pos": pos, "zoom": z}
	var nz: float = clamp(z * a1.distance_to(b1) / d0, zmin, zmax)
	var anchor := screen_to_world(pos, z, vp, (a0 + b0) * 0.5)
	var mid1 := (a1 + b1) * 0.5
	var npos := anchor - (mid1 - vp * 0.5) / nz            # world point under the fingers stays under the fingers
	return {"pos": npos, "zoom": nz}

func _ready() -> void:
	if is_inside_tree(): viewport_size = get_viewport_rect().size

func _unhandled_input(e: InputEvent) -> void: handle(e)

func handle(e: InputEvent) -> void:
	if e is InputEventScreenTouch:
		if e.pressed: touches[e.index] = e.position
		else: touches.erase(e.index)
		if touches.size() == 0: pass
	elif e is InputEventScreenDrag:
		var old: Vector2 = touches.get(e.index, e.position - e.relative)
		touches[e.index] = e.position
		if touches.size() == 1:
			position -= e.relative / zoom.x
			vel = -e.velocity / zoom.x
		elif touches.size() >= 2:
			var ks := touches.keys()
			var other = ks[0] if ks[0] != e.index else ks[1]
			var r := pinch(position, zoom.x, viewport_size, old, touches[other], e.position, touches[other], zoom_min, zoom_max)
			position = r["pos"]; zoom = Vector2(r["zoom"], r["zoom"]); vel = Vector2.ZERO
		_clamp()

func _clamp() -> void:
	position = Vector2(clamp(position.x, bounds.position.x, bounds.end.x), clamp(position.y, bounds.position.y, bounds.end.y))

func _process(dt: float) -> void:
	if touches.size() == 0 and vel.length() > 5.0:
		position += vel * dt; vel = vel * pow(0.02, dt); _clamp()
