extends Control

const ENVIRONMENT_PATH := "res://app/src/main/assets/sprites/environment/Gemini_Generated_Image_2e88ab6ffcb0cd84.png"
const BUILD_COST := 3500
const PLOT_RECTS := [
	Rect2(48, 300, 174, 138), Rect2(270, 300, 174, 138), Rect2(492, 300, 174, 138),
	Rect2(48, 610, 174, 138), Rect2(270, 610, 174, 138), Rect2(492, 610, 174, 138)
]
const TENANTS := [
	{"name":"Naya", "job":"Guru", "rent":450},
	{"name":"Dimas", "job":"Karyawan", "rent":500},
	{"name":"Sari", "job":"Perawat", "rent":550},
	{"name":"Bima", "job":"Kurir", "rent":400},
	{"name":"Rani", "job":"Desainer", "rent":600},
	{"name":"Arif", "job":"Mahasiswa", "rent":350}
]

var money := 9500
var day := 1
var selected_plot := -1
var houses: Array[Dictionary] = []
var environment: Texture2D
var message := "Pilih lahan kosong untuk mulai membangun."
var message_timer := 0.0

func _ready() -> void:
	for i in range(6):
		houses.append({"built": i == 0, "tenant": TENANTS[0].duplicate(true) if i == 0 else {}, "rent": 450})
	var image := load(ENVIRONMENT_PATH)
	if image is Texture2D:
		environment = image
	load_game()
	set_process(true)
	queue_redraw()

func _process(delta: float) -> void:
	if message_timer > 0.0:
		message_timer -= delta
		if message_timer <= 0.0:
			message = "Pilih lahan kosong untuk mulai membangun."
			queue_redraw()

func _draw() -> void:
	var size := get_viewport_rect().size
	draw_rect(Rect2(Vector2.ZERO, size), Color("#18251d"))
	draw_rect(Rect2(0, 0, 720, 116), Color("#263b2b"))
	draw_string(ThemeDB.fallback_font, Vector2(28, 48), "RUMAH KITA", HORIZONTAL_ALIGNMENT_LEFT, -1, 34, Color("#f4f0d8"))
	draw_string(ThemeDB.fallback_font, Vector2(30, 88), "SIMULASI PERUMAHAN", HORIZONTAL_ALIGNMENT_LEFT, -1, 17, Color("#b9d1a9"))
	draw_string(ThemeDB.fallback_font, Vector2(480, 48), "HARI %d" % day, HORIZONTAL_ALIGNMENT_LEFT, -1, 24, Color("#ffe6a6"))
	draw_string(ThemeDB.fallback_font, Vector2(480, 84), "Rp %s" % _format_money(money), HORIZONTAL_ALIGNMENT_LEFT, -1, 19, Color("#a9edb3"))

	if environment:
		draw_texture_rect(environment, Rect2(0, 116, 720, 770), false)
	else:
		draw_rect(Rect2(0, 116, 720, 770), Color("#63834d"))
		for y in range(116, 886, 48):
			for x in range(0, 720, 48):
				draw_rect(Rect2(x, y, 46, 46), Color("#6c8e54") if ((x + y) / 48) as int % 2 == 0 else Color("#66864e"))

	# Plot markers and house status are drawn above the uploaded environment art.
	for i in range(houses.size()):
		var r: Rect2 = PLOT_RECTS[i]
		var built: bool = houses[i].built
		var active := selected_plot == i
		draw_rect(r, Color(0.12, 0.16, 0.12, 0.86) if not built else Color(0.12, 0.12, 0.10, 0.72))
		draw_rect(r, Color("#ffe18b") if active else (Color("#a8d28b") if built else Color("#d5d5a0")), false, 5.0)
		if built:
			draw_rect(Rect2(r.position + Vector2(28, 24), Vector2(118, 82)), Color("#c8a77a"))
			draw_rect(Rect2(r.position + Vector2(42, 39), Vector2(90, 67)), Color("#e8d5ad"))
			draw_rect(Rect2(r.position + Vector2(80, 24), Vector2(22, 82)), Color("#8d6243"))
			var tenant: Dictionary = houses[i].tenant
			var tenant_name := str(tenant.get("name", "Kosong"))
			draw_string(ThemeDB.fallback_font, r.position + Vector2(12, 126), tenant_name, HORIZONTAL_ALIGNMENT_LEFT, 150, 17, Color.WHITE)
		else:
			draw_string(ThemeDB.fallback_font, r.position + Vector2(26, 78), "LAHAN KOSONG", HORIZONTAL_ALIGNMENT_LEFT, 140, 16, Color("#f2edcf"))
			draw_string(ThemeDB.fallback_font, r.position + Vector2(44, 105), "TAP PILIH", HORIZONTAL_ALIGNMENT_LEFT, 120, 14, Color("#d6dfbd"))

	# Bottom management panel
	draw_rect(Rect2(0, 900, 720, 380), Color("#202d25"))
	draw_rect(Rect2(0, 900, 720, 5), Color("#a9c78e"))
	draw_string(ThemeDB.fallback_font, Vector2(28, 944), "PENGELOLAAN PERUMAHAN", HORIZONTAL_ALIGNMENT_LEFT, -1, 23, Color("#f2efd9"))
	draw_string(ThemeDB.fallback_font, Vector2(28, 985), message, HORIZONTAL_ALIGNMENT_LEFT, 660, 18, Color("#d5e4c9"))
	_draw_button(Rect2(28, 1020, 310, 82), "BANGUN RUMAH  •  Rp3.500", Color("#587f4d"))
	_draw_button(Rect2(382, 1020, 310, 82), "TAGIH UANG SEWA", Color("#426d80"))
	_draw_button(Rect2(28, 1120, 310, 82), "ATUR / CARI PENYEWA", Color("#80623f"))
	_draw_button(Rect2(382, 1120, 310, 82), "HARI BERIKUTNYA  ›", Color("#76568b"))
	draw_string(ThemeDB.fallback_font, Vector2(28, 1248), "Tap petak untuk memilih • Progres tersimpan otomatis", HORIZONTAL_ALIGNMENT_LEFT, 660, 15, Color("#aebda9"))

func _draw_button(rect: Rect2, label: String, color: Color) -> void:
	draw_rect(rect, color)
	draw_rect(rect, Color("#e9e5c9"), false, 3.0)
	draw_string(ThemeDB.fallback_font, rect.position + Vector2(14, 49), label, HORIZONTAL_ALIGNMENT_CENTER, rect.size.x - 28, 18, Color.WHITE)

func _input(event: InputEvent) -> void:
	var point := Vector2.ZERO
	var pressed := false
	if event is InputEventScreenTouch and event.pressed:
		point = event.position
		pressed = true
	elif event is InputEventMouseButton and event.pressed and event.button_index == MOUSE_BUTTON_LEFT:
		point = event.position
		pressed = true
	if not pressed:
		return
	var view_size := get_viewport_rect().size
	point.x *= 720.0 / view_size.x
	point.y *= 1280.0 / view_size.y
	for i in range(PLOT_RECTS.size()):
		if PLOT_RECTS[i].has_point(point):
			selected_plot = i
			message = "Lahan %d dipilih. Gunakan tombol pengelolaan di bawah." % (i + 1)
			message_timer = 4.0
			queue_redraw()
			return
	if point.y >= 1020 and point.y <= 1102:
		if point.x < 360:
			_build_house()
		else:
			_collect_rent()
	elif point.y >= 1120 and point.y <= 1202:
		if point.x < 360:
			_manage_tenant()
		else:
			_next_day()

func _build_house() -> void:
	if selected_plot < 0:
		_notify("Pilih lahan terlebih dahulu.")
		return
	if houses[selected_plot].built:
		_notify("Lahan ini sudah memiliki rumah.")
		return
	if money < BUILD_COST:
		_notify("Uang belum cukup untuk membangun.")
		return
	money -= BUILD_COST
	houses[selected_plot].built = true
	houses[selected_plot].tenant = {}
	_notify("Rumah berhasil dibangun! Cari penyewa.")
	_save_game()

func _collect_rent() -> void:
	var total := 0
	for house in houses:
		if house.built and not house.tenant.is_empty():
			total += int(house.rent)
	money += total
	_notify("Pemasukan sewa terkumpul: Rp%s" % _format_money(total))
	_save_game()

func _manage_tenant() -> void:
	if selected_plot < 0 or not houses[selected_plot].built:
		_notify("Pilih rumah yang sudah dibangun.")
		return
	var house: Dictionary = houses[selected_plot]
	if not house.tenant.is_empty():
		house.tenant = {}
		_notify("Penyewa telah keluar. Rumah siap disewakan lagi.")
	else:
		var tenant_index := selected_plot % TENANTS.size()
		house.tenant = TENANTS[tenant_index].duplicate(true)
		house.rent = int(house.tenant.rent)
		_notify("%s (%s) resmi menempati rumah." % [house.tenant.name, house.tenant.job])
	_save_game()

func _next_day() -> void:
	day += 1
	_collect_rent()
	_notify("Hari %d dimulai. Sewa otomatis masuk." % day)
	_save_game()

func _notify(text: String) -> void:
	message = text
	message_timer = 4.0
	queue_redraw()

func _format_money(value: int) -> String:
	var raw := str(value)
	var result := ""
	for i in range(raw.length()):
		if i > 0 and (raw.length() - i) % 3 == 0:
			result += "."
		result += raw[i]
	return result

func _save_game() -> void:
	var cfg := ConfigFile.new()
	cfg.set_value("game", "money", money)
	cfg.set_value("game", "day", day)
	cfg.set_value("game", "houses", houses)
	cfg.save("user://rumah_kita.cfg")

func load_game() -> void:
	var cfg := ConfigFile.new()
	if cfg.load("user://rumah_kita.cfg") != OK:
		return
	money = int(cfg.get_value("game", "money", money))
	day = int(cfg.get_value("game", "day", day))
	var saved: Variant = cfg.get_value("game", "houses", houses)
	if saved is Array and saved.size() == 6:
		houses = saved
