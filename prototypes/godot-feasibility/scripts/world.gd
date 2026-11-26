class_name World
## Builds the test city. Static state keeps the prototype small.
static var cars: Array = []
static var peds: Array = []
static var n_buildings := 0
static var n := 28

static func load_atlas() -> Dictionary:
	var tex: Texture2D = load("res://assets/atlas.png")
	var f := FileAccess.open("res://assets/atlas.json", FileAccess.READ)
	var rects = JSON.parse_string(f.get_as_text())
	return {"tex": tex, "rects": rects}

static func sprite(tex: Texture2D, r: Dictionary) -> Sprite2D:
	var s := Sprite2D.new()
	var at := AtlasTexture.new(); at.atlas = tex; at.region = Rect2(r["x"], r["y"], r["w"], r["h"])
	s.texture = at; s.centered = false; s.offset = Vector2(-r["ox"], -r["oy"])        # node position == base point
	return s

static func build(root: Node2D, tex: Texture2D, rects: Dictionary, size: int, seed: int) -> void:
	n = size; cars.clear(); peds.clear(); n_buildings = 0
	var rng := RandomNumberGenerator.new(); rng.seed = seed
	var layer := TileMapLayer.new(); layer.name = "Ground"; root.add_child(layer)
	var ts := TileSet.new(); ts.tile_shape = TileSet.TILE_SHAPE_ISOMETRIC; ts.tile_layout = TileSet.TILE_LAYOUT_DIAMOND_DOWN; ts.tile_size = Vector2i(128, 64)
	var src := TileSetAtlasSource.new(); src.texture = tex; src.texture_region_size = Vector2i(128, 64)
	for i in 3: src.create_tile(Vector2i(i, 0))
	ts.add_source(src, 0); layer.tile_set = ts
	var road_x := {}; var road_y := {}
	for k in range(0, size, 7): road_x[k] = true; road_y[k] = true
	for x in size:
		for y in size:
			var c := 1 if (road_x.has(x) or road_y.has(y)) else 0
			layer.set_cell(Vector2i(x, y), 0, Vector2i(c, 0))
	layer.position = Iso.to_screen(0.5, 0.5) - layer.map_to_local(Vector2i(0, 0))
	var ents := Node2D.new(); ents.name = "Ents"; ents.y_sort_enabled = true; root.add_child(ents)
	var kinds := ["chai_l1", "shop", "house", "tower"]
	var occupied := {}
	for bx in range(1, size - 1, 7):
		for by in range(1, size - 1, 7):
			# a 5x5 block between roads: try a 2x2 building first (about 1 block in 4), then fill with 1x1 buildings
			var cells := []
			if rng.randf() < 0.25 and bx + 2 < size and by + 2 < size:
				var big := "mall" if rng.randf() < 0.5 else "factory"
				_place(ents, tex, rects, big, bx, by, 2, 2); n_buildings += 1
				for dx in 2: for dy in 2: occupied[Vector2i(bx + dx, by + dy)] = true
			for dx in 5:
				for dy in 5:
					var cx := bx + dx; var cy := by + dy
					if cx >= size or cy >= size or occupied.has(Vector2i(cx, cy)) or road_x.has(cx) or road_y.has(cy): continue
					if rng.randf() < 0.55:
						_place(ents, tex, rects, kinds[rng.randi() % kinds.size()], cx, cy, 1, 1); n_buildings += 1; occupied[Vector2i(cx, cy)] = true
	# traffic: cars run along road lines, pedestrians along the cell edges next to them
	for i in 60:
		var horizontal := rng.randf() < 0.5; var lane := (rng.randi() % (size / 7 + 1)) * 7
		var s := sprite(tex, rects["car%d_0" % (i % 4)]); ents.add_child(s)
		cars.append({"node": s, "h": horizontal, "lane": lane + (0.35 if i % 2 else 0.65), "t": rng.randf() * size, "v": rng.randf_range(1.5, 3.5) * (1 if i % 2 else -1), "col": i % 4, "tex": tex, "rects": rects})
	for i in 120:
		var horizontal2 := rng.randf() < 0.5; var lane2 := (rng.randi() % (size / 7 + 1)) * 7
		var p := sprite(tex, rects["ped%d_0" % (i % 3)]); ents.add_child(p)
		peds.append({"node": p, "h": horizontal2, "lane": lane2 + (0.05 if i % 2 else 0.95), "t": rng.randf() * size, "v": rng.randf_range(0.4, 0.9) * (1 if i % 2 else -1), "col": i % 3, "frame": 0, "ft": 0.0, "tex": tex, "rects": rects})
	step(0.0)

static func _place(ents: Node2D, tex: Texture2D, rects: Dictionary, kind: String, gx: int, gy: int, fw: int, fh: int) -> void:
	var s := sprite(tex, rects[kind]); s.position = Iso.to_screen(gx + fw, gy + fh); s.name = "%s_%d_%d" % [kind, gx, gy]
	ents.add_child(s)

static func _pos(h: bool, lane: float, t: float) -> Vector2:
	var tt := fposmod(t, float(n))
	return Iso.to_screen(tt, lane) if h else Iso.to_screen(lane, tt)

static func step(dt: float) -> void:
	for c in cars:
		c["t"] += c["v"] * dt
		var node: Sprite2D = c["node"]; node.position = _pos(c["h"], c["lane"], c["t"])
		var dir := (0 if c["v"] > 0 else 2) if c["h"] else (1 if c["v"] > 0 else 3)         # four sprite directions
		var r: Dictionary = c["rects"]["car%d_%d" % [c["col"], dir]]
		(node.texture as AtlasTexture).region = Rect2(r["x"], r["y"], r["w"], r["h"])
	for p in peds:
		p["t"] += p["v"] * dt; p["ft"] += dt
		var node2: Sprite2D = p["node"]; node2.position = _pos(p["h"], p["lane"], p["t"])
		if p["ft"] > 0.25:
			p["ft"] = 0.0; p["frame"] = 1 - p["frame"]
			var r2: Dictionary = p["rects"]["ped%d_%d" % [p["col"], p["frame"]]]
			(node2.texture as AtlasTexture).region = Rect2(r2["x"], r2["y"], r2["w"], r2["h"])
