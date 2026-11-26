extends Node2D
## Feasibility world: iso ground (TileMapLayer), Y-sorted buildings/cars/pedestrians from one atlas, pan/pinch camera, HUD, optional bench/screenshot.
const N := 28
var atlas_tex: Texture2D
var rects := {}
var ents: Node2D
var cars: Array = []
var peds: Array = []
var cam: Camera2D
var frame_us: Array = []
var args := {}

func _ready() -> void:
	for a in OS.get_cmdline_user_args():
		var kv := a.lstrip("-").split("=", true, 1)
		args[kv[0]] = kv[1] if kv.size() > 1 else "1"
	var r := World.load_atlas()
	atlas_tex = r["tex"]; rects = r["rects"]
	World.build(self, atlas_tex, rects, N, int(args.get("seed", 7)))
	ents = get_node("Ents"); cars = World.cars; peds = World.peds
	cam = Camera2D.new(); cam.set_script(load("res://scripts/cam.gd")); cam.position = Iso.to_screen(N * 0.5, N * 0.5); cam.zoom = Vector2(0.8, 0.8); add_child(cam); cam.make_current()
	var layer := CanvasLayer.new(); add_child(layer); Hud.build(layer, Hud.logical_dp(Vector2(get_window().size), get_viewport_rect().size, DisplayServer.screen_get_dpi() if DisplayServer.screen_get_dpi() > 0 else 420.0))
	if args.has("selftest"):
		var s := Suite.new(); add_child(s)
		var fails: int = await s.run()
		print("SELFTEST_DONE fails=%d" % fails); get_tree().quit(fails)
		return
	if args.has("bench") or args.has("shot"): _auto()

func _process(dt: float) -> void:
	var t0 := Time.get_ticks_usec()
	World.step(dt)
	frame_us.append(Time.get_ticks_usec() - t0)

func _auto() -> void:
	var n := int(args.get("frames", 300))
	for i in n: await get_tree().process_frame
	if args.has("shot"):
		var img := get_viewport().get_texture().get_image()
		img.save_png(String(args["shot"]))
	var s := frame_us.duplicate(); s.sort()
	var tot := 0.0
	for x in s: tot += x
	print("BENCH frames=%d script_us_mean=%.1f p95=%d max=%d nodes=%d buildings=%d cars=%d peds=%d fps=%.1f renderer=%s" % [s.size(), tot / max(1, s.size()), s[int(s.size() * 0.95)], s[-1], get_tree().get_node_count(), World.n_buildings, cars.size(), peds.size(), Engine.get_frames_per_second(), RenderingServer.get_video_adapter_name()])
	get_tree().quit()
