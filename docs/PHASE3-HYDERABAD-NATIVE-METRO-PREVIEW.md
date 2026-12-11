# Hyderabad Cyber Towers: native metro preview (QA only)

The Android Hyderabad district screen now has a separate, noninteractive Cyber Towers panorama with a live twelve-car train. It appears only on the QA flavor and only when both matching art assets decode at the expected sizes. The existing playable district board and hit regions remain unchanged. The smaller map and transparent car preserve the art from the offline preview.

The draw transform maps both painted wheel markers to their exact rail support points, preserves the reviewed width and clips the car at both map edges. Callback scheduling is limited to a visible view at about 30 fps. Host Java checked 31,709 active car states, 157 both-edge samples and 95,128 assertions (max rail error below 0.00001 logical px). Run the pure Java check with TestHyderabadMetroProjection.java plus HyderabadMetroMotion.java and HyderabadMetroProjection.java. Native Android compile, installation, Canvas rendering and performance were not verified in this pass.

The Cyber Towers business anchors are draft visual positions, not runtime business IDs. This change does not remap shops, affect the existing sandbox economy or release Hyderabad.
