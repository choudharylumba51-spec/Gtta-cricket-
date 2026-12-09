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

## Character-model pass completed (first visual pass)\n- Replaced plain capsule placeholders with individually named procedural body parts and facial details.\n- Added hair, eyes, eyebrows, nose, smile, jersey stripe/name label, shoes and batter grip hands.\n- This improves the blockout silhouette but is not photorealistic or a finished character rig.\n\n## Gatta swing animation pass completed (procedural prototype)\n- Connected batter arm/forearm/hand nodes to the shot animation.\n- DEFEND, DRIVE, PULL and CUT now use different swing poses, followed by a return-to-ready pose.\n- This is a procedural mesh/tween animation, not a skeletal animation rig; hand-to-board contact still needs visual/device validation.\n\n## Not complete yet
- Higher-quality realistic human assets, skinning and animation rigs (current characters are procedural stylised meshes).
- Natural two-hand gatta swing and recovery are not fully rigged; a coordinated procedural swing animation now moves the board, upper arms, forearms and grip hands together for each shot type.
- Bowling/shot timing windows, ball bounce/pitch collision, run completion, boundary and wicket detection from physics.
- Fielders with navigation, catching, diving and throw-back animations.
- Batting/bowling/match formats, toss and match state machine.
- Six selectable character skins and jersey/name integration.
- Cloudflare profile/match/leaderboard bridge.
- Android export templates, signing, APK build and physical-device testing.

This is a playable mechanics blockout, not a finished commercial-quality 3D cricket game. Do not distribute it as a finished APK.


## Physics-based ball outcome pass
- Removed random run/wicket/4/6 assignment after a shot; the ball's RigidBody3D motion now determines the result.
- Tracks actual travel distance and peak height to resolve 1/2/3 runs after the ball slows.
- A ball crossing the front boundary on the ground is four; an airborne ball crossing it is six.
- Contact with the roof/upper boundary counts as six; side-net contact stops the ball and is not automatically a four.
- A missed delivery crossing the batter's crease is recorded as a wicket.
- This is an initial physics-driven prototype; stump collision geometry, realistic spin/seam, fielding and in-device tuning remain.


## Basic fielding AI pass
- Added three active fielder nodes to the live shot loop.
- Fielders move toward the ball's ground position with simple chase movement and turn toward their target.
- The nearest fielder can gather a low ball and stop its motion; a reachable airborne ball can be caught for a wicket.
- A fielded ball resolves a basic 1/2/3 run result from tracked travel distance.
- This is starter chase/pickup/catch logic only; pathfinding, diving animation, throw-backs, smarter positioning and device tuning remain.


## First gameplay-mode framework pass
- Added BAT, BOWL MODE and MATCH mode selectors, plus a DELIVER control.
- Batting mode keeps the player in control of shot selection after a delivery.
- Bowling mode makes the bot respond with an automatic batting shot while the user delivers.
- Match mode transitions from the player's first innings to a bot chase with a target, and can end early when the target is reached.
- The current prototype uses a fixed six-ball over and one-wicket innings rule. Overs selection, toss, realistic opponent decision-making, full extras/rules and visual role/camera changes are still outstanding.


## Six-player selection and jersey pass
- Added selectable player names: Kanvraj, Hitesh, Ramesh, Junja, Jeetu and Manish.
- Selection updates the batter's jersey colour and displays the selected name on the jersey.
- SAVE FOREVER stores the selected character locally on this device using Godot user storage; THIS TIME applies it for the current session without saving.
- This is local-device persistence, not Cloudflare account sync. A polished profile-to-home character selection screen and unique face/body models for all six remain future work.


## Cloudflare KV bridge pass
- Added a Godot autoload that connects to the existing deployed Cloudflare Worker at the configured HTTPS API endpoint.
- Creates a guest profile once and stores the player ID/key in Godot's private local user config; no Firebase, billing setup, or payment feature was added.
- Loads the cloud profile on later launches, syncs the six-character choice and submits completed prototype innings/match results to the existing profile/matches/leaderboard endpoints.
- Cloud requests are serialized through one HTTPRequest node and report connection/save status in the game HUD.
- Cloudflare sync is code-integrated but still requires a live Android/device end-to-end test; guest identity is device-local and this prototype does not provide Gmail/password login.


## Follow-up gameplay and account sync pass
- Added mode-specific format selector: Batting 1/5 overs or Test; Bowling 1/2/3 overs; Match 1/5 overs or Test.
- Limited formats now stop after their selected ball count (6/12/18/30); Test format has no ball limit and ends on wicket.
- Match records now carry the selected format instead of always being stored as 1-over.
- "This Time Only" no longer writes the selected character to Cloudflare; "Save Forever" remains local + cloud.
- On a fresh install, a previously saved Cloudflare character is applied when there is no local saved character.
- Still requires a successful Android export and on-device play/network testing; the gameplay is a prototype, not final simulation.


## Cloud leaderboard display
- Added a game HUD button to fetch the total leaderboard from the Cloudflare Worker.
- The game displays rank, character name, total runs and wickets returned by the public leaderboard endpoint.
- Cloudflare Worker now accepts per-match character attribution, while "This Time Only" leaves the saved character preference unchanged.
