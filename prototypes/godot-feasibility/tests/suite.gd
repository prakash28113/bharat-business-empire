class_name Suite
extends Node
## Feasibility tests, runnable headless (tests/run_tests.gd) and on a device (main scene with -- --selftest).
var results := []
var fails := 0

func check(name: String, ok: bool, detail: String = "") -> void:
	results.append({"name": name, "ok": ok, "detail": detail})
	if not ok: fails += 1
	print(("PASS " if ok else "FAIL ") + name + ((" :: " + detail) if detail != "" else ""))

func run() -> int:
	test_ledger(); test_save(); test_iso(); test_depth(); test_camera(); test_atlas()
	await test_hud()
	var f := FileAccess.open("user://feasibility_results.json", FileAccess.WRITE)
	f.store_string(JSON.stringify({"engine": Engine.get_version_info()["string"], "fails": fails, "results": results}, "  ")); f.close()
	print("SUMMARY total=%d fails=%d platform=%s" % [results.size(), fails, OS.get_name()])
	return fails

# ---------------- ledger ----------------
func test_ledger() -> void:
	var l := Ledger.new()
	check("ledger: credit once, replay ignored", l.credit("a", 100) == OK and l.credit("a", 100) == OK and l.cash == 100)
	check("ledger: overspend rejected, state unchanged", l.debit("b", 101) == ERR_UNAVAILABLE and l.cash == 100)
	l.cash = Ledger.MAX - 5
	check("ledger: int64 overflow rejected", l.credit("c", 10) == ERR_PARAMETER_RANGE_ERROR and l.cash == Ledger.MAX - 5)
	var big := 9007199254740993 * 1000                 # beyond 2^53: doubles cannot hold this exactly
	check("ledger: int64 survives JSON as decimal string", Ledger.from_json(Ledger.to_json(big)) == big)
	var as_double := int(float(big))
	check("ledger: control, doubles DO lose precision (why strings are required)", as_double != big)

# ---------------- save ----------------
func _clean(dir: String) -> void:
	DirAccess.make_dir_recursive_absolute(dir)
	for f in DirAccess.get_files_at(dir): DirAccess.remove_absolute(dir.path_join(f))

func test_save() -> void:
	var dir := "user://savetest"; _clean(dir)
	var s := SaveStore.new(dir)
	check("save: first save and load", s.save({"cash": "100", "lvl": [1, 2]}) and s.load_state()["payload"]["cash"] == "100")
	s.save({"cash": "200"}); s.save({"cash": "300"})
	var r := s.load_state()
	check("save: seq increments, main loads", r["seq"] == 3 and r["source"] == "main" and r["payload"]["cash"] == "300", str(r["seq"]))
	# crash points
	s.fail_at = "mid_tmp"; var ok1 := s.save({"cash": "400"}); s.fail_at = ""
	r = s.load_state()
	check("save: crash mid-write of tmp keeps last good state", not ok1 and r["payload"]["cash"] == "300")
	s.fail_at = "after_tmp"; s.save({"cash": "500"}); s.fail_at = ""
	r = s.load_state()
	check("save: crash after tmp verified recovers newest state", r["payload"]["cash"] == "500", r["source"])
	s.fail_at = "after_bak"; s.save({"cash": "600"}); s.fail_at = ""
	r = s.load_state()
	check("save: crash between backup and swap recovers newest state (no main file)", r["payload"]["cash"] == "600", r["source"])
	s.save({"cash": "700"})
	# corruption fuzz: flip/truncate the current file, loader must never crash and must return a valid older state or none
	var rng := RandomNumberGenerator.new(); rng.seed = 11
	var good := 0; var bad := 0
	for i in 300:
		_clean(dir); var t := SaveStore.new(dir)
		t.save({"cash": "1"}); t.save({"cash": "2"})
		var f := FileAccess.open(dir.path_join("save.json"), FileAccess.READ); var txt := f.get_as_text(); f.close()
		var mode := i % 3
		if mode == 0: txt = txt.substr(0, rng.randi() % max(1, txt.length()))
		elif mode == 1:
			var p := rng.randi() % txt.length(); txt = txt.substr(0, p) + char(33 + rng.randi() % 90) + txt.substr(p + 1)
		else: txt = ""
		var w := FileAccess.open(dir.path_join("save.json"), FileAccess.WRITE); w.store_string(txt); w.close()
		var rr := t.load_state()
		if rr["source"] in ["main", "backup"] and rr["payload"].has("cash") and rr["payload"]["cash"] in ["1", "2"]: good += 1
		else: bad += 1
	check("save: 300 corruptions (truncate, bit-flip, empty) never lose both copies", bad == 0, "ok=%d bad=%d" % [good, bad])
	# migration
	_clean(dir)
	var legacy := {"cash": 12345}
	var wrapped := SaveStore.new(dir)._wrap(legacy, 1, 1)
	var w2 := FileAccess.open(dir.path_join("save.json"), FileAccess.WRITE); w2.store_string(wrapped); w2.close()
	r = SaveStore.new(dir).load_state()
	check("save: v1 -> v2 migration runs", r["migrated_from"] == 1 and r["payload"]["cash"] == "12345")
	# timing, 300 KB payload
	_clean(dir); var big := {"levels": []}
	for i in 20000: big["levels"].append([i, i * 3, "x" + str(i)])
	var t0 := Time.get_ticks_usec()
	for i in 20: SaveStore.new(dir).save(big)
	var per := (Time.get_ticks_usec() - t0) / 20000.0
	check("save: 20 saves of a ~%d KB payload, ms each" % [JSON.stringify(big).length() / 1024], per < 400.0, "%.1f ms (desktop, not a phone)" % per)

# ---------------- iso + depth ----------------
func test_iso() -> void:
	var worst := 0.0
	for i in 500:
		var g := Vector2(randf() * 40, randf() * 40)
		worst = max(worst, Iso.to_grid(Iso.to_screen(g.x, g.y)).distance_to(g))
	check("iso: screen<->grid round trip", worst < 1e-4, "worst error " + String.num_scientific(worst))

func _layout(rng: RandomNumberGenerator, count: int, size: int) -> Array:
	var occ := {}; var out := []
	var tries := 0
	while out.size() < count and tries < 20000:
		tries += 1
		var k := rng.randf(); var fw := 1; var fh := 1
		if k > 0.85: fw = 2; fh = 2
		elif k > 0.7: fw = 1; fh = 2
		var x := rng.randi() % (size - 2); var y := rng.randi() % (size - 2)
		var free := true
		for dx in fw:
			for dy in fh:
				if occ.has(Vector2i(x + dx, y + dy)): free = false
		if not free: continue
		for dx in fw:
			for dy in fh: occ[Vector2i(x + dx, y + dy)] = true
		out.append({"r": Rect2(x, y, fw, fh), "h": 60 + rng.randi() % 140})
	return out

func _screen_overlap(a: Dictionary, b: Dictionary) -> bool:
	var ra: Rect2 = a["r"]; var rb: Rect2 = b["r"]
	var ba := Rect2(Iso.to_screen(ra.position.x, ra.end.y).x, Iso.to_screen(ra.position.x, ra.position.y).y - a["h"], (ra.size.x + ra.size.y) * 64.0, (ra.size.x + ra.size.y) * 32.0 + a["h"])
	var bb := Rect2(Iso.to_screen(rb.position.x, rb.end.y).x, Iso.to_screen(rb.position.x, rb.position.y).y - b["h"], (rb.size.x + rb.size.y) * 64.0, (rb.size.x + rb.size.y) * 32.0 + b["h"])
	return ba.intersects(bb)

func test_depth() -> void:
	var rng := RandomNumberGenerator.new(); rng.seed = 5
	var pairs := 0; var viol := 0; var ties := 0; var viol_tb := 0
	for trial in 20:
		var L := _layout(rng, 120, 30)
		for i in L.size():
			for j in range(i + 1, L.size()):
				var o := Iso.order(L[i]["r"], L[j]["r"])
				if o == 0 or not _screen_overlap(L[i], L[j]): continue
				pairs += 1
				var ya: float = L[i]["r"].end.x + L[i]["r"].end.y; var yb: float = L[j]["r"].end.x + L[j]["r"].end.y
				if ya == yb: ties += 1
				elif (o < 0) != (ya < yb): viol += 1
				var ka: float = ya * 32.0 + ((int(L[i]["r"].end.x) - int(L[i]["r"].end.y)) / 2); var kb: float = yb * 32.0 + ((int(L[j]["r"].end.x) - int(L[j]["r"].end.y)) / 2)
				if ka == kb or ((o < 0) != (ka < kb)): viol_tb += 1
	print("DEPTH front-corner Y-sort over %d overlapping pairs: wrong=%d ties=%d" % [pairs, viol, ties])
	check("depth: front-corner Y-sort is ambiguous on ties for mixed 1x1/2x2 footprints (finding)", ties > 0 and viol == 0, "wrong=%d ties=%d of %d" % [viol, ties, pairs])
	check("depth: a naive x-y tie-break is NOT safe for mixed footprints (finding, rejected approach)", viol_tb > 0, "violations=%d of %d" % [viol_tb, pairs])
	# unit-cell decomposition: every footprint split into 1x1 sort objects (modular building art). Front-corner Y-sort must then be exact.
	var cell_pairs := 0; var cell_viol := 0
	rng.seed = 5
	for trial in 20:
		var L3 := _layout(rng, 120, 30); var cells := []
		for o in L3:
			var rr: Rect2 = o["r"]
			for dx in int(rr.size.x):
				for dy in int(rr.size.y): cells.append({"r": Rect2(rr.position.x + dx, rr.position.y + dy, 1, 1), "h": o["h"]})
		for i in cells.size():
			for j in range(i + 1, cells.size()):
				var o3 := Iso.order(cells[i]["r"], cells[j]["r"])
				if o3 == 0 or not _screen_overlap(cells[i], cells[j]): continue
				cell_pairs += 1
				var ya2: float = cells[i]["r"].end.x + cells[i]["r"].end.y; var yb2: float = cells[j]["r"].end.x + cells[j]["r"].end.y
				if ya2 == yb2 or ((o3 < 0) != (ya2 < yb2)): cell_viol += 1
	check("depth: all-1x1 sort objects (modular art): plain Y-sort has zero violations", cell_viol == 0, "violations=%d of %d overlapping constrained pairs, 20 layouts" % [cell_viol, cell_pairs])
	# topological z-order pass: zero violations by construction; measure cost
	var L2 := _layout(rng, 150, 32)
	var t0 := Time.get_ticks_usec()
	var order := _topo(L2)
	var dt := (Time.get_ticks_usec() - t0) / 1000.0
	var bad := 0
	var rank := {}
	for k in order.size(): rank[order[k]] = k
	for i in L2.size():
		for j in range(i + 1, L2.size()):
			var o2 := Iso.order(L2[i]["r"], L2[j]["r"])
			if o2 != 0 and _screen_overlap(L2[i], L2[j]) and ((o2 < 0) != (rank[i] < rank[j])): bad += 1
	check("depth: topological z-order pass gives zero violations on 150 objects", bad == 0 and order.size() == L2.size(), "bad=%d build_ms=%.2f" % [bad, dt])

func _topo(L: Array) -> Array:
	var n := L.size(); var indeg := []; indeg.resize(n); indeg.fill(0); var adj := []
	for i in n: adj.append([])
	for i in n:
		for j in range(i + 1, n):
			if not _screen_overlap(L[i], L[j]): continue
			var o := Iso.order(L[i]["r"], L[j]["r"])
			if o < 0: adj[i].append(j); indeg[j] += 1
			elif o > 0: adj[j].append(i); indeg[i] += 1
	var q := []; var out := []
	for i in n:
		if indeg[i] == 0: q.append(i)
	while not q.is_empty():
		var u = q.pop_front(); out.append(u)
		for v in adj[u]:
			indeg[v] -= 1
			if indeg[v] == 0: q.append(v)
	return out

# ---------------- camera ----------------
func test_camera() -> void:
	var CamScript = load("res://scripts/cam.gd")
	var vp := Vector2(1080, 1920)
	var pos := Vector2(500, 700); var z := 1.0
	var a0 := Vector2(400, 900); var b0 := Vector2(700, 900)
	var anchor = CamScript.screen_to_world(pos, z, vp, (a0 + b0) * 0.5)
	var a1 := Vector2(300, 900); var b1 := Vector2(800, 900)
	var r = CamScript.pinch(pos, z, vp, a0, b0, a1, b1, 0.5, 2.5)
	var after = CamScript.screen_to_world(r["pos"], r["zoom"], vp, (a1 + b1) * 0.5)
	check("camera: pinch keeps the world point under the fingers fixed", after.distance_to(anchor) < 0.01 and absf(r["zoom"] - 5.0 / 3.0) < 1e-4, "err %.4f zoom %.3f" % [after.distance_to(anchor), r["zoom"]])
	r = CamScript.pinch(pos, z, vp, a0, b0, Vector2(0, 900), Vector2(1080, 900), 0.5, 2.5)
	check("camera: zoom clamped to max", r["zoom"] == 2.5)
	# event-driven: two fingers via real InputEvent objects
	var cam: Camera2D = CamScript.new(); cam.position = Vector2(0, 0); cam.viewport_size = vp
	var t0 := InputEventScreenTouch.new(); t0.index = 0; t0.pressed = true; t0.position = Vector2(400, 900); cam.handle(t0)
	var t1 := InputEventScreenTouch.new(); t1.index = 1; t1.pressed = true; t1.position = Vector2(700, 900); cam.handle(t1)
	var d := InputEventScreenDrag.new(); d.index = 1; d.position = Vector2(800, 900); d.relative = Vector2(100, 0); cam.handle(d)
	check("camera: two-finger drag event zooms in", cam.zoom.x > 1.2, "zoom %.3f" % cam.zoom.x)
	var up0 := InputEventScreenTouch.new(); up0.index = 0; up0.pressed = false; cam.handle(up0)
	var up1 := InputEventScreenTouch.new(); up1.index = 1; up1.pressed = false; cam.handle(up1)
	var cam2: Camera2D = CamScript.new(); cam2.viewport_size = vp
	var p := InputEventScreenTouch.new(); p.index = 0; p.pressed = true; p.position = Vector2(500, 500); cam2.handle(p)
	var dr := InputEventScreenDrag.new(); dr.index = 0; dr.position = Vector2(400, 500); dr.relative = Vector2(-100, 0); cam2.handle(dr)
	check("camera: one-finger drag pans opposite to the finger", cam2.position.x == 100.0)
	cam2.position = Vector2(99999, 99999); cam2._clamp()
	check("camera: bounds clamp", cam2.position.x <= cam2.bounds.end.x and cam2.position.y <= cam2.bounds.end.y)
	cam.free(); cam2.free()

# ---------------- atlas ----------------
func test_atlas() -> void:
	var a := World.load_atlas()
	var tex: Texture2D = a["tex"]; var rects: Dictionary = a["rects"]
	var okc := 0
	for k in rects:
		var r: Dictionary = rects[k]
		if r["x"] >= 0 and r["y"] >= 0 and r["x"] + r["w"] <= tex.get_width() and r["y"] + r["h"] <= tex.get_height(): okc += 1
	check("atlas: all %d sprite regions lie inside the %dx%d atlas" % [rects.size(), tex.get_width(), tex.get_height()], okc == rects.size())
	var img := tex.get_image()
	var r2: Dictionary = rects["tower"]
	var any_opaque := false
	for x in range(r2["x"], r2["x"] + r2["w"], 4):
		for y in range(r2["y"], r2["y"] + r2["h"], 4):
			if img.get_pixel(x, y).a > 0.5: any_opaque = true
	check("atlas: sprite region contains pixels (import pipeline kept the PNG)", any_opaque)

# ---------------- HUD ----------------
func test_hud() -> void:
	# real device px (w, h) and density (px per dp). Project stretch = canvas_items + expand on a 1080x1920 base.
	var devices := {"720x1280 @2.0": [720, 1280, 2.0], "1080x1920 @2.625": [1080, 1920, 2.625], "1080x2400 @2.625": [1080, 2400, 2.625], "1080x2640 @2.75": [1080, 2640, 2.75],
		"1440x3120 @3.5": [1440, 3120, 3.5], "tablet 1600x2560 @2.0": [1600, 2560, 2.0], "landscape 2400x1080 @2.625": [2400, 1080, 2.625], "small 480x854 @1.5": [480, 854, 1.5]}
	for name in devices:
		var d: Array = devices[name]
		var scale: float = min(d[0] / 1080.0, d[1] / 1920.0)               # canvas_items stretch with aspect=expand keeps the base-size fit
		var lw := roundi(d[0] / scale); var lh := roundi(d[1] / scale)
		var sv := SubViewport.new(); sv.size = Vector2i(lw, lh); get_tree().root.add_child(sv)
		var h := Hud.build(sv, d[2] / scale)
		await get_tree().process_frame; await get_tree().process_frame
		var vr := Rect2(Vector2.ZERO, Vector2(lw, lh))
		var outside := 0; var small := 0; var nbtn := 0
		var min_logical: float = 48.0 * d[2] / scale
		var stack := [h]
		while not stack.is_empty():
			var n: Node = stack.pop_back()
			for c in n.get_children(): stack.append(c)
			if n is Button:
				nbtn += 1
				var rr: Rect2 = (n as Control).get_global_rect()
				if not vr.encloses(rr.grow(-0.5)): outside += 1
				if min(rr.size.x, rr.size.y) < min_logical * 0.97: small += 1
		var top := (h.find_child("TopBar", true, false) as Control).get_global_rect(); var bot := (h.find_child("BottomNav", true, false) as Control).get_global_rect()
		var overlap := top.intersects(bot)
		check("hud %s (logical %dx%d): %d buttons inside screen, >=48dp, bars don't overlap" % [name, lw, lh, nbtn], outside == 0 and small == 0 and not overlap, "outside=%d small=%d overlap=%s need>=%.0f px" % [outside, small, str(overlap), min_logical])
		sv.queue_free()
