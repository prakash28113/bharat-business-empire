class_name SaveStore
## Versioned, checksummed, atomic local save with a rolling backup. Files: save.json (current), save.bak (previous good), save.tmp (in-flight).
const VERSION := 2
var dir: String
var fail_at := ""                                    # test hook: "after_tmp", "after_bak", "mid_tmp"

func _init(d: String = "user://") -> void: dir = d
func _p(n: String) -> String: return dir.path_join(n)

## The payload is stored as a JSON *string* and the checksum covers that exact text. (Re-serialising a parsed payload is not safe:
## Godot parses every JSON number as a float, so 12345 would come back as 12345.0 and the checksum would change.)
func _wrap(payload: Dictionary, seq: int, version: int = VERSION) -> String:
	var pj := JSON.stringify(payload, "", true)
	return JSON.stringify({"v": version, "seq": seq, "payload_json": pj, "sha256": pj.sha256_text()}, "", true)

func _read_valid(path: String) -> Dictionary:
	if not FileAccess.file_exists(path): return {}
	var f := FileAccess.open(path, FileAccess.READ)
	if f == null: return {}
	var txt := f.get_as_text(); f.close()
	var j = JSON.parse_string(txt)
	if typeof(j) != TYPE_DICTIONARY or not j.has("payload_json") or not j.has("sha256") or not j.has("v") or not j.has("seq"): return {}
	if typeof(j["payload_json"]) != TYPE_STRING or String(j["payload_json"]).sha256_text() != j["sha256"]: return {}
	var p = JSON.parse_string(j["payload_json"])
	if typeof(p) != TYPE_DICTIONARY: return {}
	j["payload"] = p
	return j

func save(payload: Dictionary) -> bool:
	var cur := _read_valid(_p("save.json"))
	var seq: int = int(cur["seq"]) + 1 if cur.has("seq") else 1
	var data := _wrap(payload, seq)
	var t := FileAccess.open(_p("save.tmp"), FileAccess.WRITE)
	if t == null: return false
	if fail_at == "mid_tmp":
		t.store_string(data.substr(0, data.length() / 2)); t.close(); return false      # simulated crash: truncated tmp
	t.store_string(data); t.flush(); t.close()
	if _read_valid(_p("save.tmp")).is_empty(): return false                              # verify before touching the good file
	if fail_at == "after_tmp": return false
	var da := DirAccess.open(dir)
	if FileAccess.file_exists(_p("save.json")):
		if FileAccess.file_exists(_p("save.bak")): da.remove("save.bak")
		da.rename("save.json", "save.bak")
	if fail_at == "after_bak": return false
	return da.rename("save.tmp", "save.json") == OK

## Returns {source: main|tmp|backup|none, payload, seq, migrated_from}
func load_state() -> Dictionary:
	var best := {}
	var src := "none"
	for pair in [["main", "save.json"], ["tmp", "save.tmp"], ["backup", "save.bak"]]:
		var j := _read_valid(_p(pair[1]))
		if not j.is_empty() and (best.is_empty() or int(j["seq"]) > int(best["seq"])):
			best = j; src = pair[0]
	if best.is_empty(): return {"source": "none", "payload": {}, "seq": 0, "migrated_from": 0}
	var payload: Dictionary = best["payload"]
	var from_v := int(best["v"])
	if from_v < VERSION: payload = _migrate(payload, from_v)
	return {"source": src, "payload": payload, "seq": int(best["seq"]), "migrated_from": from_v if from_v < VERSION else 0}

func _migrate(p: Dictionary, v: int) -> Dictionary:
	var out := p.duplicate(true)
	if v < 2:                                         # example step: v1 stored cash as a number, v2 as a decimal string
		if out.has("cash") and typeof(out["cash"]) != TYPE_STRING: out["cash"] = str(int(out["cash"]))
	return out
