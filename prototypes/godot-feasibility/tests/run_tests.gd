extends SceneTree
## Headless runner: godot --headless --path . --script res://tests/run_tests.gd
func _initialize() -> void:
	var s := Suite.new()
	root.add_child.call_deferred(s)
	await process_frame
	await process_frame
	var fails: int = await s.run()
	quit(1 if fails else 0)
