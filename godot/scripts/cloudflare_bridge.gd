extends Node
## Cloudflare KV bridge for guest identity, character preference and match history.
signal cloud_status(message: String)
signal profile_loaded(profile: Dictionary)
signal leaderboard_loaded(players: Array)
const API_BASE := "https://gatta-cricket-api.choudharylumba51.workers.dev"
var http: HTTPRequest
var player_id := ""
var player_key := ""
var authenticated := false
var request_busy := false
var request_queue: Array[Dictionary] = []
var current_request: Dictionary = {}

func _ready() -> void:
    http = HTTPRequest.new()
    http.timeout = 15.0
    add_child(http)
    http.request_completed.connect(_on_request_completed)

func ensure_guest(player_name: String = "Player") -> void:
    var config := ConfigFile.new()
    if config.load("user://gatta_cloud.cfg") == OK:
        player_id = str(config.get_value("cloud", "player_id", ""))
        player_key = str(config.get_value("cloud", "player_key", ""))
    if not player_id.is_empty() and player_key.length() >= 24:
        _enqueue("/api/player/profile", HTTPClient.METHOD_GET, {}, true, "profile")
    else:
        _enqueue("/api/auth/guest", HTTPClient.METHOD_POST, {"name": player_name}, false, "guest")

func save_character(character_name: String, save_forever: bool) -> void:
    if not save_forever:
        return
    var id := character_name.to_lower()
    if not ["kanvraj", "hitesh", "ramesh", "junja", "jeetu", "manish"].has(id):
        return
    if not authenticated:
        cloud_status.emit("Cloud profile is still connecting")
        return
    _enqueue("/api/player/character", HTTPClient.METHOD_PUT, {"characterId": id, "saveForever": save_forever}, true, "character")

func fetch_leaderboard() -> void:
    _enqueue("/api/leaderboard?period=total", HTTPClient.METHOD_GET, {}, false, "leaderboard")

func submit_match(mode: String, format: String, character_name: String, runs: int, balls: int, wickets: int, result: String) -> void:
    if not authenticated:
        cloud_status.emit("Match saved locally; cloud profile is not connected")
        return
    var mode_value := mode.to_lower()
    if not ["batting", "bowling", "match"].has(mode_value):
        mode_value = "match"
    var format_value := format
    if not ["batting-1-over", "batting-5-over", "test", "bowling-1-over", "bowling-2-over", "bowling-3-over", "match-1-over", "match-5-over", "match-test"].has(format_value):
        format_value = mode_value + "-1-over"
    _enqueue("/api/matches", HTTPClient.METHOD_POST, {
        "mode": mode_value,
        "format": format_value,
        "characterId": character_name.to_lower(),
        "runs": maxi(0, runs),
        "balls": maxi(1, balls),
        "wickets": maxi(0, wickets),
        "result": result
    }, true, "match")

func _enqueue(path: String, method: int, payload: Dictionary, needs_auth: bool, kind: String) -> void:
    request_queue.append({"path": path, "method": method, "payload": payload, "needs_auth": needs_auth, "kind": kind})
    _pump_queue()

func _pump_queue() -> void:
    if request_busy or request_queue.is_empty():
        return
    current_request = request_queue.pop_front()
    var headers := PackedStringArray(["Content-Type: application/json"])
    if current_request.needs_auth:
        headers.append("X-Player-Id: " + player_id)
        headers.append("X-Player-Key: " + player_key)
    var payload: Dictionary = current_request.payload
    var body := "" if current_request.method == HTTPClient.METHOD_GET else JSON.stringify(payload)
    request_busy = true
    var err := http.request(API_BASE + current_request.path, headers, current_request.method, body)
    if err != OK:
        request_busy = false
        cloud_status.emit("Cloud request could not start (%d)" % err)
        _pump_queue()

func _on_request_completed(result: int, response_code: int, _headers: PackedStringArray, body: PackedByteArray) -> void:
    request_busy = false
    var parsed: Variant = JSON.parse_string(body.get_string_from_utf8())
    if result != HTTPRequest.RESULT_SUCCESS or response_code < 200 or response_code >= 300 or not parsed is Dictionary:
        cloud_status.emit("Cloud connection issue • HTTP %d" % response_code)
        _pump_queue()
        return
    var kind: String = current_request.get("kind", "")
    if kind == "guest":
        player_id = str(parsed.get("playerId", ""))
        player_key = str(parsed.get("playerKey", ""))
        if not player_id.is_empty() and player_key.length() >= 24:
            var config := ConfigFile.new()
            config.set_value("cloud", "player_id", player_id)
            config.set_value("cloud", "player_key", player_key)
            config.save("user://gatta_cloud.cfg")
            authenticated = true
            cloud_status.emit("Cloud profile connected")
            profile_loaded.emit(parsed.get("profile", {}))
        else:
            cloud_status.emit("Cloud guest profile response was incomplete")
    elif kind == "profile":
        authenticated = true
        profile_loaded.emit(parsed.get("profile", {}))
        cloud_status.emit("Cloud profile connected")
    elif kind == "character":
        cloud_status.emit("Character preference synced to Cloudflare")
    elif kind == "match":
        cloud_status.emit("Match result saved to Cloudflare")
    elif kind == "leaderboard":
        leaderboard_loaded.emit(parsed.get("players", []))
        cloud_status.emit("Cloudflare leaderboard loaded")
    _pump_queue()
