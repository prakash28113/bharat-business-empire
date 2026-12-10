"""Attach diagnostic 17-lot art review to a candidate; not runtime calibration."""
import json,sys,hashlib
from pathlib import Path
from PIL import Image
import numpy as np
from scipy.optimize import linear_sum_assignment
image, review, out = map(Path,sys.argv[1:])
in_data=json.loads(review.read_text())
assert in_data["num_detected"]==17
im=Image.open(image).convert("RGBA")
assert im.size==tuple(in_data["image_size"])
assert im.getchannel("A").getextrema()==(255,255)
w,h=im.size
old=np.array([[56+(i%4)*98+(i//4%2)*19,37+(i//4)*44] for i in range(17)]).astype(float)
new=np.array([j["center_xy"] for j in in_data["plots"]]).astype(float)
new*=np.array([450/w,265/h])
a,b=linear_sum_assignment(np.linalg.norm(old[:,None,:]-new[None,:,:],axis=2))
for i,j in zip(a,b):
 e=in_data["plots"][j]
 e.update(provisional_existing_plot_id=int(i),old_board_center=old[i].tolist(),new_art_center_in_old_board_normalized=np.round(new[j],3).tolist(),displacement_old_board_units=round(np.linalg.norm(old[i]-new[j]),2))
in_data.update(review_status="17 open parcels, visually checked and detected. Centers and tentative old IDs are not touch/footprint polygons.",source_sha256=hashlib.sha256(image.read_bytes()).hexdigest(),integration="No direct replacement: trace individual polygons and validate parcel overlays, business bases/pivots, HQ reservation, road graph, viewport scaling, and save IDs. Keep this art-only until the candidate meets those guards.")
out.write_text(json.dumps(in_data,indent=2)+"\n")
print("17 candidate IDs, maximum displacement",max(v["displacement_old_board_units"] for v in in_data["plots"]))
