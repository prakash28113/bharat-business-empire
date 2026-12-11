#!/bin/bash
set -euo pipefail
cd "$(dirname "$0")"
TMP="$(mktemp -d)"
trap 'rm -rf "$TMP"' EXIT
read -r city_count business_count < <(python3 - <<'PY'
import json
j=json.load(open('qa-roster-inventory.json'))
r=j['city_rosters']
assert list(r)==['mumbai','hyderabad','bengaluru','delhi']
assert all(len(x)==17 for x in r.values())
ids=[i['id'] for x in r.values() for i in x]
assert len(ids)==len(set(ids))==68
for city,shops in r.items():
    for i,item in enumerate(shops,1):
        assert item['id'].startswith(city+':') and item['slot']==i
        if city!='mumbai': assert item['plot']==f'{city}:plot:{i:02d}'
assert j['required_four_city_stage_slots']==340
a=j['art']; assert len(a['mumbai_qa'])==len(a['hyderabad_cyber_qa'])==51
assert len(a['mumbai_legacy_units_owned_map'])==48
assert len(a['mumbai_legacy_alt_painted_variants'])==25
assert not a['delhi_stage_atlases'] and not a['bengaluru_stage_atlases']
print(len(r),len(next(iter(r.values()))))
PY
)
# Source launch works on the shared host even when javac is not installed.
{
  head -n 1 BuildingArtStagesHostTest.java
  tail -n +2 BuildingArtStagesHostTest.java
  tail -n +2 BuildingArtStages.java
} > "$TMP/BuildingArtStagesHostTest.java"
java "$TMP/BuildingArtStagesHostTest.java" "$city_count" "$business_count"
