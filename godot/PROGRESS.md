# Development progress

## Implemented in this prototype
- Godot 4 project structure and main 3D scene.
- Covered veranda practice-net blockout with roof, three pillars, side/back net walls, pitch, creases and wickets.
- Behind-the-batter 3D camera, directional light and fill light.
- Five procedural 3D player models with shaped torso, neck, head, hair, facial features, segmented arms/legs, shoes and jersey labels (stylised geometry; not scanned/realistic human assets).
- Rectangular exam-pad/gatta board prop (not a conventional cricket bat).
- RigidBody3D cricket ball with collision shape, gravity, ground/pitch collision and bounce material.
- Touch UI buttons for BOWL, DEFEND, DRIVE, PULL, CUT and RESET.
- Prototype score, wicket and ball counter.
- Basic shot timing window; shots now travel away from the batter rather than toward the camera.
- One-over / one-wicket prototype innings completion and reset flow.

## Character-model pass completed (first visual pass)\n- Replaced plain capsule placeholders with individually named procedural body parts and facial details.\n- Added hair, eyes, eyebrows, nose, smile, jersey stripe/name label, shoes and batter grip hands.\n- This improves the blockout silhouette but is not photorealistic or a finished character rig.\n\n## Not complete yet
- Higher-quality realistic human assets, skinning and animation rigs (current characters are procedural stylised meshes).
- Fully articulated two-hand grip and natural gatta swing animation (hands are now placed at the board corners, but are not yet rigged/animated).
- Bowling/shot timing windows, ball bounce/pitch collision, run completion, boundary and wicket detection from physics.
- Fielders with navigation, catching, diving and throw-back animations.
- Batting/bowling/match formats, toss and match state machine.
- Six selectable character skins and jersey/name integration.
- Cloudflare profile/match/leaderboard bridge.
- Android export templates, signing, APK build and physical-device testing.

This is a playable mechanics blockout, not a finished commercial-quality 3D cricket game. Do not distribute it as a finished APK.
