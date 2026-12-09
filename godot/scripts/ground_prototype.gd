extends Node3D
## Playable 3D prototype: covered practice net, gatta board, bowling ball,
## shot buttons, basic rigid-body ball flight and over/score HUD.
## Art remains procedural placeholders until proper rigged/licensed assets are added.

const GREEN := Color("#176344")
const PITCH := Color("#bda77b")
const NET := Color("#7da4a0", 0.42)
const LIME := Color("#c9f36b")
const BALL_RED := Color("#d94343")
const CHARACTER_NAMES := ["Kanvraj", "Hitesh", "Ramesh", "Junja", "Jeetu", "Manish"]
const CHARACTER_COLORS := [Color("#1683bd"), Color("#d45b45"), Color("#7b55b5"), Color("#268b72"), Color("#d49b35"), Color("#bd477c")]

var batter: Node3D
var batter_name_tag: Label3D
var character_picker: OptionButton
var selected_character := "Kanvraj"
var selected_format := "batting-1-over"
var format_picker: OptionButton
var board: MeshInstance3D
var batter_left_arm: MeshInstance3D
var batter_right_arm: MeshInstance3D
var batter_left_forearm: MeshInstance3D
var batter_right_forearm: MeshInstance3D
var batter_left_hand: MeshInstance3D
var batter_right_hand: MeshInstance3D
var ball: RigidBody3D
var fielders: Array[Node3D] = []
var fielder_dive_lock := false
enum PlayMode { BATTING, BOWLING, MATCH }
var play_mode: PlayMode = PlayMode.BATTING
var innings_number := 1
var first_innings_score := 0
var chase_target := 0
var bot_batting := false
var bot_delivery_timer := 0.0
var score := 0
var wickets := 0
var balls_faced := 0
var ball_live := false
var shot_in_progress := false
var shot_age := 0.0
var shot_peak_height := 0.0
var shot_max_distance := 0.0
var innings_over := false
var cloud_match_submitted := false
var score_label: Label
var message_label: Label

func _ready() -> void:
    _build_world()
    _build_ground()
    _build_net_structure()
    _build_pitch()
    _build_players()
    _build_ball()
    _build_hud()
    CloudBridge.cloud_status.connect(_on_cloud_status)
    CloudBridge.profile_loaded.connect(_on_cloud_profile_loaded)
    CloudBridge.leaderboard_loaded.connect(_on_leaderboard_loaded)
    CloudBridge.ensure_guest(selected_character)
    _set_message("BATTING MODE • Tap DELIVER, then choose a shot")

func _mat(color: Color, roughness := 0.82) -> StandardMaterial3D:
    var m := StandardMaterial3D.new()
    m.albedo_color = color
    m.roughness = roughness
    return m

func _box(parent: Node3D, name: String, size: Vector3, pos: Vector3, color: Color) -> MeshInstance3D:
    var node := MeshInstance3D.new()
    node.name = name
    var mesh := BoxMesh.new()
    mesh.size = size
    node.mesh = mesh
    node.position = pos
    node.material_override = _mat(color)
    parent.add_child(node)
    return node

func _static_box(name: String, size: Vector3, pos: Vector3) -> void:
    var body := StaticBody3D.new()
    body.name = name + "_Collision"
    body.position = pos
    var shape_node := CollisionShape3D.new()
    var shape := BoxShape3D.new()
    shape.size = size
    shape_node.shape = shape
    body.add_child(shape_node)
    add_child(body)

func _capsule(parent: Node3D, name: String, radius: float, height: float, pos: Vector3, color: Color) -> MeshInstance3D:
    var node := MeshInstance3D.new()
    node.name = name
    var mesh := CapsuleMesh.new()
    mesh.radius = radius
    mesh.height = height
    node.mesh = mesh
    node.position = pos
    node.material_override = _mat(color)
    parent.add_child(node)
    return node

func _sphere(parent: Node3D, name: String, radius: float, pos: Vector3, color: Color) -> MeshInstance3D:
    var node := MeshInstance3D.new()
    node.name = name
    var mesh := SphereMesh.new()
    mesh.radius = radius
    mesh.height = radius * 2.0
    node.mesh = mesh
    node.position = pos
    node.material_override = _mat(color, 0.42)
    parent.add_child(node)
    return node

func _build_world() -> void:
    var env := WorldEnvironment.new()
    var e := Environment.new()
    e.background_mode = Environment.BG_COLOR
    e.background_color = Color("#0b1d20")
    e.ambient_light_source = Environment.AMBIENT_SOURCE_COLOR
    e.ambient_light_color = Color("#b8d4c5")
    e.ambient_light_energy = 0.65
    e.tonemap_mode = Environment.TONE_MAPPER_FILMIC
    env.environment = e
    add_child(env)

    var sun := DirectionalLight3D.new()
    sun.rotation_degrees = Vector3(-48, -28, 0)
    sun.light_energy = 1.45
    sun.shadow_enabled = true
    add_child(sun)

    var fill := OmniLight3D.new()
    fill.position = Vector3(0, 3.7, 2.0)
    fill.light_energy = 1.1
    fill.omni_range = 15.0
    add_child(fill)

    var camera := Camera3D.new()
    camera.position = Vector3(0, 5.6, 12.8)
    camera.look_at(Vector3(0, 1.2, -0.8), Vector3.UP)
    camera.fov = 54
    add_child(camera)
    camera.current = true

func _build_ground() -> void:
    _box(self, "PracticeGround", Vector3(18, 0.25, 25), Vector3(0, -0.14, -1), GREEN)
    _static_box("PracticeGround", Vector3(18, 0.25, 25), Vector3(0, -0.14, -1))
    _box(self, "LeftBoundaryStrip", Vector3(0.12, 0.02, 22), Vector3(-8.8, 0.01, -1), Color("#d2d8bd"))
    _box(self, "RightBoundaryStrip", Vector3(0.12, 0.02, 22), Vector3(8.8, 0.01, -1), Color("#d2d8bd"))

func _build_net_structure() -> void:
    for x in [-7.5, 0.0, 7.5]:
        _box(self, "RoofPillar", Vector3(0.28, 4.8, 0.28), Vector3(x, 2.35, -7.2), Color("#aab6ad"))
    _box(self, "CoveredRoof", Vector3(16, 0.35, 17), Vector3(0, 4.9, -1.0), Color("#34484a"))
    _box(self, "BackNet", Vector3(15.5, 4.3, 0.06), Vector3(0, 2.55, -9.0), NET)
    _box(self, "LeftSideNet", Vector3(0.06, 4.2, 16.0), Vector3(-7.7, 2.5, -1.0), NET)
    _box(self, "RightSideNet", Vector3(0.06, 4.2, 16.0), Vector3(7.7, 2.5, -1.0), NET)
    for x in range(-7, 8):
        _box(self, "NetVertical", Vector3(0.018, 4.1, 0.025), Vector3(float(x), 2.55, -8.94), Color("#8eaaa4"))
    for y in range(1, 5):
        _box(self, "NetHorizontal", Vector3(15.2, 0.018, 0.025), Vector3(0, float(y), -8.94), Color("#8eaaa4"))

func _build_pitch() -> void:
    _box(self, "Pitch", Vector3(4.1, 0.08, 15.5), Vector3(0, 0.03, -0.2), PITCH)
    _static_box("Pitch", Vector3(4.1, 0.08, 15.5), Vector3(0, 0.03, -0.2))
    for z in [-6.8, 6.3]:
        _box(self, "Crease", Vector3(4.1, 0.025, 0.12), Vector3(0, 0.09, z), Color("#f2ead8"))
    for z in [-7.35, 7.0]:
        for x in [-0.28, 0.0, 0.28]:
            _box(self, "Stump", Vector3(0.075, 0.9, 0.075), Vector3(x, 0.52, z), Color("#eee7d2"))

func _player(name: String, pos: Vector3, shirt: Color, is_batter := false) -> Node3D:
    var p := Node3D.new()
    p.name = name
    p.position = pos
    # Face each player toward the centre of the practice pitch.
    if pos.z < 0.0:
        p.rotation.y = PI
    add_child(p)

    var skin := Color("#b87955")
    var dark := Color("#202630")
    var trim := Color("#f2f0e8")

    # Tailored, stylised human silhouette: torso, waist and neck.
    _capsule(p, "Jersey_Torso", 0.34, 1.18, Vector3(0, 1.20, 0), shirt)
    _box(p, "Jersey_Waist", Vector3(0.55, 0.25, 0.34), Vector3(0, 0.70, 0), shirt.darkened(0.12))
    _capsule(p, "Neck", 0.105, 0.25, Vector3(0, 1.83, 0), skin)
    _sphere(p, "Head", 0.255, Vector3(0, 2.08, 0), skin)

    # Hair cap and side locks give the head a readable profile.
    _sphere(p, "Hair_Cap", 0.258, Vector3(0, 2.20, 0.025), Color("#202027"))
    _box(p, "Hair_Front", Vector3(0.34, 0.09, 0.16), Vector3(0, 2.24, -0.17), Color("#202027"))
    _capsule(p, "Hair_Left", 0.065, 0.22, Vector3(-0.235, 2.08, 0.015), Color("#202027"))
    _capsule(p, "Hair_Right", 0.065, 0.22, Vector3(0.235, 2.08, 0.015), Color("#202027"))

    # Eyes, brows, nose and a subtle smile are placed on the front (-Z) face.
    for eye_x in [-0.085, 0.085]:
        _sphere(p, "Eye", 0.025, Vector3(eye_x, 2.105, -0.235), Color("#211b18"))
        _box(p, "Eyebrow", Vector3(0.075, 0.018, 0.025), Vector3(eye_x, 2.155, -0.235), Color("#33231d"))
    _sphere(p, "Nose", 0.035, Vector3(0, 2.045, -0.265), skin.lightened(0.12))
    _box(p, "Smile", Vector3(0.085, 0.014, 0.018), Vector3(0, 1.985, -0.247), Color("#633b35"))

    # Articulated-looking arms and legs built from rounded segments.
    var left_arm := _capsule(p, "Left_Upper_Arm", 0.115, 0.66, Vector3(-0.39, 1.38, -0.015), skin)
    left_arm.rotation_degrees.z = -18
    var right_arm := _capsule(p, "Right_Upper_Arm", 0.115, 0.66, Vector3(0.39, 1.38, -0.015), skin)
    right_arm.rotation_degrees.z = 18
    var left_forearm := _capsule(p, "Left_Forearm", 0.095, 0.56, Vector3(-0.48, 1.02, -0.10), skin)
    var right_forearm := _capsule(p, "Right_Forearm", 0.095, 0.56, Vector3(0.48, 1.02, -0.10), skin)
    if is_batter:
        batter_left_arm = left_arm
        batter_right_arm = right_arm
        batter_left_forearm = left_forearm
        batter_right_forearm = right_forearm

    _capsule(p, "Left_Thigh", 0.13, 0.60, Vector3(-0.17, 0.47, 0), dark)
    _capsule(p, "Right_Thigh", 0.13, 0.60, Vector3(0.17, 0.47, 0), dark)
    _box(p, "Left_Shoe", Vector3(0.23, 0.13, 0.38), Vector3(-0.17, 0.10, -0.055), dark.lightened(0.12))
    _box(p, "Right_Shoe", Vector3(0.23, 0.13, 0.38), Vector3(0.17, 0.10, -0.055), dark.lightened(0.12))

    # Jersey piping and a visible player label.
    _box(p, "Jersey_Stripe", Vector3(0.045, 0.88, 0.018), Vector3(0, 1.22, -0.345), trim)
    var name_tag := Label3D.new()
    name_tag.name = "Jersey_Name"
    name_tag.text = selected_character.to_upper() if is_batter else name.replace("_", " ").to_upper()
    if is_batter:
        batter_name_tag = name_tag
    name_tag.font_size = 24
    name_tag.pixel_size = 0.004
    name_tag.position = Vector3(0, 1.42, -0.36)
    name_tag.modulate = Color.WHITE
    p.add_child(name_tag)

    if is_batter:
        # Two visible hands sit near the upper corners of the rectangular board.
        board = _box(p, "RECTANGULAR_GATTA_BOARD", Vector3(0.72, 1.58, 0.13), Vector3(0.48, 1.15, -0.46), Color("#c79b62"))
        board.rotation_degrees = Vector3(-10, 0, -13)
        _box(p, "Board_Rim", Vector3(0.80, 1.66, 0.075), Vector3(0.48, 1.15, -0.53), Color("#684a2f"))
        batter_left_hand = _sphere(p, "Left_Grip_Hand", 0.105, Vector3(0.13, 1.78, -0.50), skin)
        batter_right_hand = _sphere(p, "Right_Grip_Hand", 0.105, Vector3(0.82, 1.78, -0.50), skin)
        _box(p, "Left_Glove_Cuff", Vector3(0.20, 0.12, 0.16), Vector3(0.13, 1.68, -0.48), Color("#eee8d9"))
        _box(p, "Right_Glove_Cuff", Vector3(0.20, 0.12, 0.16), Vector3(0.82, 1.68, -0.48), Color("#eee8d9"))
    return p

func _build_players() -> void:
    batter = _player("Selected_Batter", Vector3(0, 0.1, 6.2), Color("#1683bd"), true)
    _player("Bot_Bowler", Vector3(0, 0.1, -6.2), Color("#e15f42"))
    fielders.clear()
    fielders.append(_player("Fielder_Left", Vector3(-4.4, 0.1, -1.5), Color("#268b72")))
    fielders.append(_player("Fielder_Right", Vector3(4.4, 0.1, -1.5), Color("#8551b8")))
    fielders.append(_player("Fielder_Back", Vector3(0, 0.1, -3.5), Color("#d49b35")))

func _build_ball() -> void:
    ball = RigidBody3D.new()
    ball.name = "PhysicsCricketBall"
    ball.mass = 0.16
    ball.gravity_scale = 1.0
    var bounce_material := PhysicsMaterial.new()
    bounce_material.bounce = 0.58
    bounce_material.friction = 0.32
    ball.physics_material_override = bounce_material
    ball.continuous_cd = true
    ball.position = Vector3(0.15, 1.15, -4.6)
    var mesh := SphereMesh.new()
    mesh.radius = 0.13
    mesh.height = 0.26
    var visual := MeshInstance3D.new()
    visual.mesh = mesh
    visual.material_override = _mat(BALL_RED, 0.28)
    ball.add_child(visual)
    var collision := CollisionShape3D.new()
    var shape := SphereShape3D.new()
    shape.radius = 0.13
    collision.shape = shape
    ball.add_child(collision)
    add_child(ball)
    ball.freeze = true

func _build_hud() -> void:
    var layer := CanvasLayer.new()
    add_child(layer)
    var panel := PanelContainer.new()
    panel.position = Vector2(20, 18)
    panel.custom_minimum_size = Vector2(460, 84)
    layer.add_child(panel)
    var column := VBoxContainer.new()
    panel.add_child(column)
    score_label = Label.new()
    score_label.add_theme_font_size_override("font_size", 25)
    score_label.add_theme_color_override("font_color", LIME)
    column.add_child(score_label)
    message_label = Label.new()
    message_label.add_theme_font_size_override("font_size", 15)
    column.add_child(message_label)
    _refresh_score()

    var character_row := HBoxContainer.new()
    column.add_child(character_row)
    var character_title := Label.new()
    character_title.text = "PLAYER"
    character_row.add_child(character_title)
    character_picker = OptionButton.new()
    character_picker.size_flags_horizontal = Control.SIZE_EXPAND_FILL
    for character_name in CHARACTER_NAMES:
        character_picker.add_item(character_name)
    character_picker.item_selected.connect(_on_character_selected)
    character_row.add_child(character_picker)
    var save_character_button := Button.new()
    save_character_button.text = "SAVE FOREVER"
    save_character_button.pressed.connect(_save_character_forever)
    character_row.add_child(save_character_button)
    var temporary_character_button := Button.new()
    temporary_character_button.text = "THIS TIME"
    temporary_character_button.pressed.connect(_use_character_this_time)
    character_row.add_child(temporary_character_button)
    var leaderboard_button := Button.new()
    leaderboard_button.text = "LEADERBOARD"
    leaderboard_button.pressed.connect(CloudBridge.fetch_leaderboard)
    character_row.add_child(leaderboard_button)
    _load_saved_character()
    var format_row := HBoxContainer.new()
    column.add_child(format_row)
    var format_title := Label.new()
    format_title.text = "FORMAT"
    format_row.add_child(format_title)
    format_picker = OptionButton.new()
    format_picker.size_flags_horizontal = Control.SIZE_EXPAND_FILL
    format_picker.item_selected.connect(_on_format_selected)
    format_row.add_child(format_picker)
    _refresh_format_options()

    var controls := HBoxContainer.new()
    controls.anchor_left = 0.0
    controls.anchor_right = 1.0
    controls.anchor_top = 1.0
    controls.anchor_bottom = 1.0
    controls.offset_left = 18
    controls.offset_right = -18
    controls.offset_top = -82
    controls.offset_bottom = -18
    controls.add_theme_constant_override("separation", 12)
    layer.add_child(controls)
    _add_button(controls, "BAT", func(): _select_mode(PlayMode.BATTING))
    _add_button(controls, "BOWL MODE", func(): _select_mode(PlayMode.BOWLING))
    _add_button(controls, "MATCH", func(): _select_mode(PlayMode.MATCH))
    _add_button(controls, "DELIVER", _bowl)
    _add_button(controls, "DEFEND", func(): _play_shot("DEFEND"))
    _add_button(controls, "DRIVE", func(): _play_shot("DRIVE"))
    _add_button(controls, "PULL", func(): _play_shot("PULL"))
    _add_button(controls, "CUT", func(): _play_shot("CUT"))
    _add_button(controls, "RESET", _reset_innings)

func _add_button(parent: HBoxContainer, caption: String, callback: Callable) -> void:
    var button := Button.new()
    button.text = caption
    button.size_flags_horizontal = Control.SIZE_EXPAND_FILL
    button.custom_minimum_size = Vector2(0, 56)
    button.add_theme_font_size_override("font_size", 17)
    button.pressed.connect(callback)
    parent.add_child(button)

func _on_character_selected(index: int) -> void:
    if index < 0 or index >= CHARACTER_NAMES.size():
        return
    selected_character = CHARACTER_NAMES[index]
    _apply_selected_character()

func _apply_selected_character() -> void:
    if not batter:
        return
    var index := CHARACTER_NAMES.find(selected_character)
    if index < 0:
        index = 0
    var jersey := batter.get_node_or_null("Jersey_Torso") as MeshInstance3D
    if jersey:
        jersey.material_override = _mat(CHARACTER_COLORS[index])
    if batter_name_tag:
        batter_name_tag.text = selected_character.to_upper()
    _set_message("PLAYER SELECTED • %s" % selected_character.to_upper())

func _save_character_forever() -> void:
    CloudBridge.save_character(selected_character, true)
    var config := ConfigFile.new()
    config.set_value("player", "character", selected_character)
    var result := config.save("user://gatta_player.cfg")
    if result == OK:
        _set_message("%s • SAVED ON THIS DEVICE" % selected_character.to_upper())
    else:
        _set_message("SAVE FAILED • YOU CAN STILL USE THIS TIME")

func _use_character_this_time() -> void:
    _apply_selected_character()
    _set_message("%s • THIS SESSION ONLY" % selected_character.to_upper())

func _load_saved_character() -> void:
    var config := ConfigFile.new()
    if config.load("user://gatta_player.cfg") == OK:
        var saved_name: String = str(config.get_value("player", "character", "Kanvraj"))
        var saved_index := CHARACTER_NAMES.find(saved_name)
        if saved_index >= 0:
            selected_character = saved_name
            character_picker.select(saved_index)
    _apply_selected_character()

func _on_leaderboard_loaded(players: Array) -> void:
    var lines: Array[String] = ["CLOUD LEADERBOARD • TOTAL"]
    for player in players:
        if player is Dictionary:
            lines.append("%s. %s • %d runs • %d wickets" % [
                str(player.get("rank", "-")),
                str(player.get("characterName", "Player")),
                int(player.get("runs", 0)),
                int(player.get("wickets", 0))
            ])
    _set_message("\n".join(lines))

func _on_cloud_profile_loaded(profile: Dictionary) -> void:
    var local_config := ConfigFile.new()
    if local_config.load("user://gatta_player.cfg") == OK:
        return
    if bool(profile.get("saveCharacter", false)):
        var cloud_character := str(profile.get("selectedCharacter", ""))
        var cloud_index := CHARACTER_NAMES.find(cloud_character.capitalize())
        if cloud_index >= 0:
            selected_character = CHARACTER_NAMES[cloud_index]
            if character_picker:
                character_picker.select(cloud_index)
            _apply_selected_character()

func _refresh_score() -> void:
    if score_label:
        score_label.text = "GATTA CRICKET 3D     %d/%d     %d BALLS" % [score, wickets, balls_faced]

func _set_message(value: String) -> void:
    if message_label:
        message_label.text = value

func _on_format_selected(index: int) -> void:
    if index >= 0 and index < format_picker.item_count:
        selected_format = str(format_picker.get_item_metadata(index))
        _select_mode(play_mode)

func _refresh_format_options() -> void:
    if not format_picker:
        return
    format_picker.clear()
    var options: Array[String] = []
    if play_mode == PlayMode.BATTING:
        options = ["batting-1-over", "batting-5-over", "test"]
    elif play_mode == PlayMode.BOWLING:
        options = ["bowling-1-over", "bowling-2-over", "bowling-3-over"]
    else:
        options = ["match-1-over", "match-5-over", "match-test"]
    if not options.has(selected_format):
        selected_format = options[0]
    for i in range(options.size()):
        format_picker.add_item(options[i].replace("-", " ").to_upper())
        format_picker.set_item_metadata(i, options[i])
        if options[i] == selected_format:
            format_picker.select(i)

func _balls_limit() -> int:
    if selected_format.ends_with("-5-over"):
        return 30
    if selected_format.ends_with("-3-over"):
        return 18
    if selected_format.ends_with("-2-over"):
        return 12
    if selected_format.ends_with("-1-over"):
        return 6
    return 0

func _select_mode(next_mode: PlayMode) -> void:
    play_mode = next_mode
    innings_number = 1
    first_innings_score = 0
    chase_target = 0
    bot_batting = next_mode == PlayMode.BOWLING
    _refresh_format_options()
    _reset_innings()
    var mode_name: String = ["BATTING", "BOWLING", "MATCH"][int(play_mode)]
    var format_label: String = selected_format.replace("-", " ").to_upper()
    _set_message("%s MODE • %s • Tap DELIVER" % [mode_name, format_label])

func _bowl() -> void:
    if ball_live or shot_in_progress or innings_over:
        return
    ball.freeze = false
    ball.global_position = Vector3(randf_range(-0.22, 0.22), 1.0, -5.9)
    ball.linear_velocity = Vector3(randf_range(-0.18, 0.18), 0.35, 5.2)
    ball.angular_velocity = Vector3(5, 0, 0)
    ball_live = true
    bot_delivery_timer = 0.0
    if bot_batting:
        _set_message("YOU ARE BOWLING • BOT IS BATTING")
    else:
        _set_message("BALL COMING • Choose your shot!")

func _play_shot(kind: String) -> void:
    if bot_batting:
        _set_message("YOU ARE BOWLING • BOT IS BATTING")
        return
    if not ball_live:
        _set_message("Tap BOWL first!")
        return
    if ball.global_position.z < 3.7 or ball.global_position.z > 6.7:
        _set_message("TIMING MISS • Wait until the ball reaches you")
        return
    balls_faced += 1
    var lift := 0.0
    var forward := -5.0
    var lateral := 0.0
    match kind:
        "DEFEND":
            forward = -2.0
            lift = 0.4
        "DRIVE":
            forward = -8.0
            lift = 3.0
        "PULL":
            forward = -5.0
            lateral = 3.0
            lift = 4.0
        "CUT":
            forward = -4.0
            lateral = -5.0
            lift = 2.2
    ball.linear_velocity = Vector3(lateral, lift, forward)
    _animate_gatta_swing(kind)
    # Let rigid-body motion decide the outcome; no random run assignment.
    ball_live = false
    shot_in_progress = true
    shot_age = 0.0
    shot_peak_height = ball.global_position.y
    shot_max_distance = 0.0
    _set_message("SHOT IN PLAY • Ball physics deciding runs...")


func _animate_gatta_swing(kind: String) -> void:
    # Animate both arms and the rectangular board as one coordinated swing.
    var board_tilt := -48.0
    var arm_left := -42.0
    var arm_right := 38.0
    var fore_left := 32.0
    var fore_right := -30.0
    match kind:
        "DEFEND":
            board_tilt = -28.0
            arm_left = -28.0
            arm_right = 25.0
            fore_left = 20.0
            fore_right = -18.0
        "PULL":
            board_tilt = -62.0
            arm_left = -52.0
            arm_right = 48.0
        "CUT":
            board_tilt = -38.0
            arm_left = -34.0
            arm_right = 30.0

    var swing := create_tween()
    swing.set_parallel(true)
    swing.tween_property(board, "rotation_degrees:z", board_tilt, 0.13)
    swing.tween_property(batter_left_arm, "rotation_degrees:z", arm_left, 0.13)
    swing.tween_property(batter_right_arm, "rotation_degrees:z", arm_right, 0.13)
    swing.tween_property(batter_left_forearm, "rotation_degrees:z", fore_left, 0.13)
    swing.tween_property(batter_right_forearm, "rotation_degrees:z", fore_right, 0.13)
    swing.tween_property(batter_left_hand, "position:y", 1.68, 0.13)
    swing.tween_property(batter_right_hand, "position:y", 1.68, 0.13)
    swing.chain().set_parallel(true)
    swing.tween_property(board, "rotation_degrees:z", -13.0, 0.24)
    swing.tween_property(batter_left_arm, "rotation_degrees:z", -18.0, 0.24)
    swing.tween_property(batter_right_arm, "rotation_degrees:z", 18.0, 0.24)
    swing.tween_property(batter_left_forearm, "rotation_degrees:z", 0.0, 0.24)
    swing.tween_property(batter_right_forearm, "rotation_degrees:z", 0.0, 0.24)
    swing.tween_property(batter_left_hand, "position:y", 1.78, 0.24)
    swing.tween_property(batter_right_hand, "position:y", 1.78, 0.24)

func _reset_ball_position() -> void:
    ball.freeze = true
    ball.global_position = Vector3(0.15, 1.15, -4.6)
    ball.linear_velocity = Vector3.ZERO
    ball.angular_velocity = Vector3.ZERO

func _reset_innings() -> void:
    innings_number = 1
    first_innings_score = 0
    chase_target = 0
    score = 0
    wickets = 0
    balls_faced = 0
    ball_live = false
    shot_in_progress = false
    shot_age = 0.0
    innings_over = false
    cloud_match_submitted = false
    if play_mode == PlayMode.BOWLING:
        bot_batting = true
    elif play_mode == PlayMode.BATTING:
        bot_batting = false
    elif play_mode == PlayMode.MATCH:
        bot_batting = innings_number == 2
    _reset_ball_position()
    _refresh_score()
    _set_message("INNINGS RESET • Tap BOWL")

func _process(delta: float) -> void:
    if not ball or ball.freeze:
        return

    if ball_live:
        if bot_batting:
            bot_delivery_timer += delta
            if bot_delivery_timer > 0.38 and ball.global_position.z > 2.7:
                _bot_play_shot()
                return
        # A delivery passing the batter's crease without a shot hits the stumps.
        if ball.global_position.z > 6.72:
            wickets += 1
            balls_faced += 1
            ball_live = false
            _refresh_score()
            _finish_ball("MISSED • WICKET")
            return
        if ball.global_position.y < -0.3 or ball.global_position.z < -10.0 or abs(ball.global_position.x) > 9.0:
            ball_live = false
            _finish_ball("WIDE / DEAD BALL")
            return

    if shot_in_progress:
        _update_fielders(delta)
        shot_age += delta
        shot_peak_height = maxf(shot_peak_height, ball.global_position.y)
        shot_max_distance = maxf(shot_max_distance, Vector2(ball.global_position.x, ball.global_position.z).distance_to(Vector2(0.0, 6.2)))

        # Front net boundary: a grounded ball is four; an airborne ball is six.
        if ball.global_position.z <= -8.45:
            if ball.global_position.y > 0.55 or shot_peak_height > 2.15:
                score += 6
                _finish_ball("SIX! • Cleared the front boundary")
            else:
                score += 4
                _finish_ball("FOUR! • Reached the front boundary")
            return

        # Roof contact/upper boundary counts as six in this small covered net.
        if ball.global_position.y >= 4.72:
            score += 6
            _finish_ball("SIX! • Hit the roof boundary")
            return

        # Side net contact stops the ball; it is not automatically a boundary.
        if abs(ball.global_position.x) >= 7.35:
            ball.linear_velocity = Vector3.ZERO

        # Resolve a running score from actual travel distance after the ball slows.
        if (ball.linear_velocity.length() < 0.65 and shot_age > 0.65) or shot_age > 8.0 or ball.global_position.y < -0.25:
            var runs := 0
            if shot_max_distance >= 7.0:
                runs = 3
            elif shot_max_distance >= 4.8:
                runs = 2
            elif shot_max_distance >= 2.4:
                runs = 1
            score += runs
            _finish_ball("%d RUN%s • Based on ball travel" % [runs, "" if runs == 1 else "S"])

func _bot_play_shot() -> void:
    if not ball_live:
        return
    var shot_kind := randi_range(0, 3)
    var lateral: float = [-2.8, 0.0, 2.8, 1.2][shot_kind]
    var forward: float = [-5.8, -7.2, -4.8, -6.2][shot_kind]
    var lift: float = [1.8, 2.6, 3.4, 1.2][shot_kind]
    ball.linear_velocity = Vector3(lateral, lift, forward)
    balls_faced += 1
    ball_live = false
    shot_in_progress = true
    shot_age = 0.0
    shot_peak_height = ball.global_position.y
    shot_max_distance = 0.0
    _set_message("BOT SHOT • FIELDERS CHASING")

func _update_fielders(delta: float) -> void:
    if fielders.is_empty() or not ball:
        return

    var ball_ground := Vector3(ball.global_position.x, 0.1, ball.global_position.z)
    var closest_fielder: Node3D = null
    var closest_distance := INF

    # Every fielder independently chases the live ball; the nearest one attempts
    # the pickup/catch while the others converge as backup.
    for fielder in fielders:
        var target := ball_ground
        var offset := fielder.global_position.distance_to(ball_ground)
        if offset < closest_distance:
            closest_distance = offset
            closest_fielder = fielder

        var speed := 4.8 if offset > 2.0 else 3.2
        fielder.global_position = fielder.global_position.move_toward(target, speed * delta)
        var direction := ball_ground - fielder.global_position
        if direction.length() > 0.08:
            fielder.rotation.y = atan2(direction.x, direction.z)

    if closest_fielder == null:
        return

    var pickup_distance := closest_fielder.global_position.distance_to(ball_ground)
    # A reachable airborne ball can be caught; low balls are stopped and gathered.
    if ball.global_position.y > 0.62 and ball.global_position.y < 2.65 and pickup_distance < 0.9 and ball.linear_velocity.length() < 12.0:
        ball.freeze = true
        ball.global_position = ball_ground + Vector3(0, 0.55, 0)
        wickets += 1
        _set_message("TAKEN! • FIELDER CATCH")
        _finish_ball("CAUGHT! WICKET")
        return

    if ball.global_position.y <= 0.62 and pickup_distance < 0.72:
        ball.linear_velocity = Vector3.ZERO
        ball.angular_velocity = Vector3.ZERO
        var runs := 0
        if shot_max_distance >= 7.0:
            runs = 3
        elif shot_max_distance >= 4.8:
            runs = 2
        elif shot_max_distance >= 2.4:
            runs = 1
        score += runs
        _finish_ball("FIELDed • %d RUN%s" % [runs, "" if runs == 1 else "S"])

func _finish_ball(result_text: String) -> void:
    shot_in_progress = false
    ball_live = false
    _refresh_score()
    if play_mode == PlayMode.MATCH and innings_number == 2 and score >= chase_target:
        innings_over = true
        _submit_match_to_cloud("won")
        _set_message("MATCH WON! • TARGET %d CHASED • %d/%d" % [chase_target, score, wickets])
        return
    var limit := _balls_limit()
    if wickets >= 1 or (limit > 0 and balls_faced >= limit):
        if play_mode == PlayMode.MATCH and innings_number == 1:
            first_innings_score = score
            chase_target = first_innings_score + 1
            innings_number = 2
            score = 0
            wickets = 0
            balls_faced = 0
            bot_batting = true
            _reset_ball_position()
            _refresh_score()
            _set_message("INNINGS 1 DONE • TARGET %d • NOW BOWL!" % chase_target)
            return
        innings_over = true
        var match_result := "completed"
        if play_mode == PlayMode.MATCH:
            var outcome := "MATCH WON!" if score >= chase_target else "MATCH LOST"
            match_result = "won" if score >= chase_target else "lost"
            _set_message("%s • %d/%d in %d balls • RESET" % [outcome, score, wickets, balls_faced])
        else:
            _set_message("%s • INNINGS COMPLETE • %d/%d in %d balls • RESET" % [result_text, score, wickets, balls_faced])
        _submit_match_to_cloud(match_result)
        return
    _set_message("%s • Tap BOWL for next ball" % result_text)
    _reset_ball_position()


func _submit_match_to_cloud(result: String) -> void:
    if cloud_match_submitted:
        return
    cloud_match_submitted = true
    var mode_name: String = ["batting", "bowling", "match"][int(play_mode)]
    CloudBridge.submit_match(mode_name, selected_format, selected_character, score, balls_faced, wickets, result)

func _on_cloud_status(message: String) -> void:
    if message_label:
        message_label.text = message
