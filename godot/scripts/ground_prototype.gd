extends Node3D
## First 3D blockout for Gatta Cricket. Art primitives are placeholders,
## intentionally keeping the requested covered-net layout and exam-pad board.

const GREEN := Color("#176344")
const PITCH := Color("#bda77b")
const NET := Color("#7da4a0", 0.42)
const LIME := Color("#c9f36b")

func _ready() -> void:
    _build_world()
    _build_ground()
    _build_net_structure()
    _build_pitch()
    _build_players()
    _build_ball()
    _build_hud()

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
    node.material_override = _mat(color, 0.45)
    parent.add_child(node)
    return node

func _build_world() -> void:
    var env := WorldEnvironment.new()
    var e := Environment.new()
    e.background_mode = Environment.BG_COLOR
    e.background_color = Color("#0b1d20")
    e.ambient_light_source = Environment.AMBIENT_SOURCE_COLOR
    e.ambient_light_color = Color("#b8d4c5")
    e.ambient_light_energy = 0.55
    e.tonemap_mode = Environment.TONE_MAPPER_FILMIC
    env.environment = e
    add_child(env)

    var sun := DirectionalLight3D.new()
    sun.rotation_degrees = Vector3(-48, -28, 0)
    sun.light_energy = 1.35
    sun.shadow_enabled = true
    add_child(sun)

    var camera := Camera3D.new()
    camera.position = Vector3(0, 5.4, 11.5)
    camera.look_at(Vector3(0, 1.0, -0.5), Vector3.UP)
    camera.fov = 56
    add_child(camera)
    camera.current = true

func _build_ground() -> void:
    _box(self, "PracticeGround", Vector3(18, 0.25, 25), Vector3(0, -0.14, -1), GREEN)
    _box(self, "LeftBoundaryStrip", Vector3(0.12, 0.02, 22), Vector3(-8.8, 0.01, -1), Color("#d2d8bd"))
    _box(self, "RightBoundaryStrip", Vector3(0.12, 0.02, 22), Vector3(8.8, 0.01, -1), Color("#d2d8bd"))

func _build_net_structure() -> void:
    # Three front pillars and a covered veranda-style roof.
    for x in [-7.5, 0.0, 7.5]:
        _box(self, "RoofPillar", Vector3(0.28, 4.8, 0.28), Vector3(x, 2.35, -7.2), Color("#aab6ad"))
    _box(self, "CoveredRoof", Vector3(16, 0.35, 17), Vector3(0, 4.9, -1.0), Color("#34484a"))
    # Rear and side mesh panels.
    _box(self, "BackNet", Vector3(15.5, 4.3, 0.06), Vector3(0, 2.55, -9.0), NET)
    _box(self, "LeftSideNet", Vector3(0.06, 4.2, 16.0), Vector3(-7.7, 2.5, -1.0), NET)
    _box(self, "RightSideNet", Vector3(0.06, 4.2, 16.0), Vector3(7.7, 2.5, -1.0), NET)
    # Visible mesh grid on rear panel.
    for x in range(-7, 8):
        _box(self, "NetVertical", Vector3(0.018, 4.1, 0.025), Vector3(float(x), 2.55, -8.94), Color("#8eaaa4"))
    for y in range(1, 5):
        _box(self, "NetHorizontal", Vector3(15.2, 0.018, 0.025), Vector3(0, float(y), -8.94), Color("#8eaaa4"))

func _build_pitch() -> void:
    _box(self, "Pitch", Vector3(4.1, 0.08, 15.5), Vector3(0, 0.03, -0.2), PITCH)
    for z in [-6.8, 6.3]:
        _box(self, "Crease", Vector3(4.1, 0.025, 0.12), Vector3(0, 0.09, z), Color("#f2ead8"))
    for z in [-7.35, 7.0]:
        for x in [-0.28, 0.0, 0.28]:
            _box(self, "Stump", Vector3(0.075, 0.9, 0.075), Vector3(x, 0.52, z), Color("#eee7d2"))

func _player(name: String, pos: Vector3, shirt: Color, board := false) -> void:
    var p := Node3D.new()
    p.name = name
    p.position = pos
    add_child(p)
    _capsule(p, "Body", 0.34, 1.35, Vector3(0, 1.0, 0), shirt)
    _sphere(p, "Head", 0.25, Vector3(0, 1.95, 0), Color("#c98f68"))
    _box(p, "LeftLeg", Vector3(0.16, 0.72, 0.18), Vector3(-0.17, 0.35, 0), Color("#202c35"))
    _box(p, "RightLeg", Vector3(0.16, 0.72, 0.18), Vector3(0.17, 0.35, 0), Color("#202c35"))
    if board:
        var pad := _box(p, "RECTANGULAR_GATTA_BOARD", Vector3(0.78, 1.65, 0.12), Vector3(0.48, 1.05, -0.48), Color("#c79b62"))
        pad.rotation_degrees.x = -12
        pad.rotation_degrees.z = -12
        _box(p, "Board_Rim", Vector3(0.86, 1.73, 0.08), Vector3(0.48, 1.05, -0.54), Color("#684a2f"))

func _build_players() -> void:
    _player("Selected_Batter", Vector3(0, 0.1, 6.2), Color("#1683bd"), true)
    _player("Bot_Bowler", Vector3(0, 0.1, -6.2), Color("#e15f42"))
    _player("Fielder_Left", Vector3(-4.4, 0.1, -1.5), Color("#268b72"))
    _player("Fielder_Right", Vector3(4.4, 0.1, -1.5), Color("#8551b8"))
    _player("Fielder_Back", Vector3(0, 0.1, -3.5), Color("#d49b35"))

func _build_ball() -> void:
    _sphere(self, "CricketBall", 0.13, Vector3(0.3, 0.45, 1.0), Color("#d94343"))

func _build_hud() -> void:
    var layer := CanvasLayer.new()
    add_child(layer)
    var title := Label.new()
    title.text = "GATTA CRICKET 3D  •  COVERED NET PRACTICE"
    title.position = Vector2(28, 20)
    title.add_theme_font_size_override("font_size", 26)
    title.add_theme_color_override("font_color", LIME)
    layer.add_child(title)
    var note := Label.new()
    note.text = "3D BLOCKOUT — realistic character models, animation and ball physics are the next production stage."
    note.position = Vector2(28, 60)
    note.add_theme_font_size_override("font_size", 15)
    note.add_theme_color_override("font_color", Color("#e2eee7"))
    layer.add_child(note)
