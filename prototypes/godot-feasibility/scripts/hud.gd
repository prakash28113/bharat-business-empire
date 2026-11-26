class_name Hud
## Game-style HUD built from containers so it reflows at any aspect ratio. Returns the root Control.
## Logical pixels per dp: real density (dpi/160) divided by the stretch scale (real px per logical px).
static func logical_dp(window_px: Vector2, logical: Vector2, dpi: float) -> float:
	var stretch: float = window_px.x / max(1.0, logical.x)
	return (dpi / 160.0) / max(0.01, stretch)

static func build(parent: Node, dp: float = 2.625) -> Control:
	var font_px := roundi(16.8 * dp)
	var btn := ceili(56.0 * dp)                                  # >= 48 dp touch target with margin
	var root := Control.new(); root.name = "HudRoot"; root.set_anchors_preset(Control.PRESET_FULL_RECT); root.mouse_filter = Control.MOUSE_FILTER_IGNORE
	parent.add_child(root)
	var margin := MarginContainer.new(); margin.name = "Safe"; margin.set_anchors_preset(Control.PRESET_FULL_RECT); margin.mouse_filter = Control.MOUSE_FILTER_IGNORE
	var sa := DisplayServer.get_display_safe_area()
	for side in ["left", "right", "top", "bottom"]: margin.add_theme_constant_override("margin_" + side, 16)
	root.add_child(margin)
	var v := VBoxContainer.new(); v.name = "V"; v.mouse_filter = Control.MOUSE_FILTER_IGNORE; margin.add_child(v)
	var top := PanelContainer.new(); top.name = "TopBar"; top.add_theme_stylebox_override("panel", _box(Color(0.10, 0.07, 0.04, 0.88), 28)); v.add_child(top)
	var h := HBoxContainer.new(); h.add_theme_constant_override("separation", 24); top.add_child(h)
	var cash := Label.new(); cash.name = "Cash"; cash.text = "₹ 1,24,56,789"; cash.add_theme_font_size_override("font_size", font_px); cash.size_flags_horizontal = Control.SIZE_EXPAND_FILL; h.add_child(cash)
	var inc := Label.new(); inc.name = "Income"; inc.text = "+₹ 3.2L/min"; inc.add_theme_font_size_override("font_size", font_px - 8); inc.add_theme_color_override("font_color", Color(0.55, 0.9, 0.5)); h.add_child(inc)
	var gear := Button.new(); gear.name = "Settings"; gear.text = "⚙"; gear.custom_minimum_size = Vector2(btn, btn); gear.add_theme_font_size_override("font_size", font_px); h.add_child(gear)
	var mid := Control.new(); mid.name = "Spacer"; mid.size_flags_vertical = Control.SIZE_EXPAND_FILL; mid.mouse_filter = Control.MOUSE_FILTER_IGNORE; v.add_child(mid)
	var bot := PanelContainer.new(); bot.name = "BottomNav"; bot.add_theme_stylebox_override("panel", _box(Color(0.10, 0.07, 0.04, 0.92), 36)); v.add_child(bot)
	var nav := HBoxContainer.new(); nav.add_theme_constant_override("separation", 12); bot.add_child(nav)
	for n in ["City", "Shop", "Market", "Estate", "More"]:
		var b := Button.new(); b.name = "Nav" + n; b.text = n; b.custom_minimum_size = Vector2(0, btn); b.size_flags_horizontal = Control.SIZE_EXPAND_FILL
		b.add_theme_font_size_override("font_size", font_px - 10); b.add_theme_stylebox_override("normal", _box(Color(0.80, 0.55, 0.15), 24)); b.add_theme_stylebox_override("pressed", _box(Color(0.95, 0.75, 0.3), 24))
		b.add_theme_color_override("font_color", Color(0.15, 0.08, 0.02)); b.clip_text = false; nav.add_child(b)
	return root

static func _box(c: Color, r: int) -> StyleBoxFlat:
	var s := StyleBoxFlat.new(); s.bg_color = c; s.set_corner_radius_all(r); s.content_margin_left = 24; s.content_margin_right = 24; s.content_margin_top = 14; s.content_margin_bottom = 14
	s.border_color = Color(1, 0.85, 0.4, 0.5); s.set_border_width_all(3); return s
