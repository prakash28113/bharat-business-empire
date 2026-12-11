# Hyderabad southwest junction: host QA only

One bottom-left four-way junction of the 1200×514 Cyber Towers QA map. No live game or git changes. Existing metro is outside this pilot and not touched.

The 16s scene guides two walkers along the west pavement, stops them to face each other, lets them turn toward the painted west-side storefront, and sends them back to their starting marks. Vehicle enters in the NE lane. The west sidewalk constable has an IDLE / HOLD PALM / WAVE THROUGH state; the vehicle brakes to the designated stop line, waits with speed zero, and accelerates out on release. A delayed-signal regression checks the same stop line is held when release is delayed; this is a timed choreography, not a general junction AI. At cycle seam the vehicle is invisible at both ends.

## Run from this folder
```sh
java Junction.java > junction-samples.csv
python verify.py
```
Java 21 source-file launch. Pillow is used for map pixel evidence; main JDK class has no Android or image dependencies. Cue/runtime state samples and the screenshot can be used for native renderer integration; camera and timer are not modified here.

## Assets and limits
Audit found the native metro QA branch's RegionalDistrictPreview file (blob 4230730b9f83fc0fbe18699930e8f477d6e32643) renders the painted metro and interactive plots, not pedestrians/constable logic. That class on the integrated-art and streetscape branches also doesn't have NPC logic. The workspace's earlier Living City study used vector vehicle/pedestrian stand-ins. The painted street-life sheet has one angle/pose for each pedestrian and no constable gesture set. This pilot deliberately adds no placeholder NPC images and makes no art or Android claim: painted side/turn/walk cycles, three constable poses, native draw-order and device checks remain. The map already paints a foreground lamp across the vehicle's projected route. Samples there are explicitly separated from asphalt pixels; native compositing should preserve its foreground occlusion. One vehicle / two pedestrians are tested here; no general traffic network, business purchase gating or actual crossing interlock.
