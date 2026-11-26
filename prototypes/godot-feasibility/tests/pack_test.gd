extends SceneTree
## On-demand city content: load a separately exported .pck at runtime. Usage: godot --headless --path <proj without city_packs> --script res://tests/pack_test.gd -- <pck>
func _initialize() -> void:
	var path: String = OS.get_cmdline_user_args()[0]
	var before := ResourceLoader.exists("res://city_packs/mumbai/mumbai.tscn")
	var t0 := Time.get_ticks_usec()
	var ok := ProjectSettings.load_resource_pack(path)
	var dt := (Time.get_ticks_usec() - t0) / 1000.0
	var after := ResourceLoader.exists("res://city_packs/mumbai/mumbai.tscn")
	var tex_ok := false; var json_ok := false
	if after:
		var n: Node = (load("res://city_packs/mumbai/mumbai.tscn") as PackedScene).instantiate()
		tex_ok = n is Sprite2D and (n as Sprite2D).texture.get_size() == Vector2(128, 64)
		n.free()
		var f := FileAccess.open("res://city_packs/mumbai/city.json", FileAccess.READ)
		json_ok = f != null and JSON.parse_string(f.get_as_text())["city"] == "Mumbai"
	var good := (not before) and ok and after and tex_ok and json_ok
	print("PACKTEST %s absent_before=%s loaded=%s present_after=%s texture=%s json=%s load_ms=%.1f size_bytes=%d" % ["PASS" if good else "FAIL", str(not before), str(ok), str(after), str(tex_ok), str(json_ok), dt, FileAccess.get_file_as_bytes(path).size()])
	quit(0 if good else 1)
