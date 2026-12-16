package com.zkshogun.nomoscity.compat;

import com.flowpowered.math.vector.Vector2d;
import com.flowpowered.math.vector.Vector3d;
import com.zkshogun.nomoscity.NomosCity;
import com.zkshogun.nomoscity.province.ClaimChunks;
import com.zkshogun.nomoscity.province.ClaimOutline;
import com.zkshogun.nomoscity.province.FactionColors;
import com.zkshogun.nomoscity.province.Province;
import com.zkshogun.nomoscity.province.ProvinceSavedData;
import com.zkshogun.nomoscity.province.ProvinceService;
import de.bluecolored.bluemap.api.BlueMapAPI;
import de.bluecolored.bluemap.api.BlueMapMap;
import de.bluecolored.bluemap.api.BlueMapWorld;
import de.bluecolored.bluemap.api.markers.MarkerSet;
import de.bluecolored.bluemap.api.markers.POIMarker;
import de.bluecolored.bluemap.api.markers.ShapeMarker;
import de.bluecolored.bluemap.api.math.Color;
import de.bluecolored.bluemap.api.math.Shape;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.locale.Language;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.atomic.AtomicReference;

final class BlueMapBridge {
	private static final String SET_ID = "nomos-city-provinces";
	private static final String PREFIX = "nomos-city:";

	private static final AtomicReference<MinecraftServer> SERVER = new AtomicReference<>();
	private static final Set<String> UNMATCHED = new HashSet<>();

	private BlueMapBridge() {
	}

	static void start() {
		ServerLifecycleEvents.SERVER_STARTED.register(server -> {
			SERVER.set(server);
			refresh(server);
		});
		ServerLifecycleEvents.SERVER_STOPPING.register(server -> SERVER.compareAndSet(server, null));
		BlueMapAPI.onEnable(api -> {
			MinecraftServer server = SERVER.get();
			if (server != null) {
				server.execute(() -> refresh(server));
			}
		});
	}

	static void refresh(MinecraftServer server) {
		Optional<BlueMapAPI> api = BlueMapAPI.getInstance();
		if (api.isEmpty()) {
			return;
		}
		sync(api.get(), server);
	}

	private static void sync(BlueMapAPI api, MinecraftServer server) {
		Map<String, List<Province>> byDimension = new HashMap<>();
		for (Province province : ProvinceSavedData.get(server).all()) {
			byDimension.computeIfAbsent(province.dimension(), key -> new ArrayList<>()).add(province);
		}
		Map<String, List<Province>> byMap = new HashMap<>();
		for (ServerLevel level : server.getAllLevels()) {
			String dimension = level.dimension().location().toString();
			List<Province> provinces = byDimension.remove(dimension);
			if (provinces == null || provinces.isEmpty()) {
				continue;
			}
			Optional<BlueMapWorld> world = world(api, level);
			if (world.isEmpty()) {
				if (UNMATCHED.add(dimension)) {
					NomosCity.LOGGER.warn("BlueMap has no map for dimension {}", dimension);
				}
				continue;
			}
			UNMATCHED.remove(dimension);
			for (BlueMapMap map : world.get().getMaps()) {
				byMap.computeIfAbsent(map.getId(), key -> new ArrayList<>()).addAll(provinces);
			}
		}
		for (String dimension : byDimension.keySet()) {
			if (UNMATCHED.add(dimension)) {
				NomosCity.LOGGER.warn("BlueMap has no loaded world for dimension {}", dimension);
			}
		}
		for (BlueMapMap map : api.getMaps()) {
			write(server, map, byMap.getOrDefault(map.getId(), List.of()));
		}
	}

	private static Optional<BlueMapWorld> world(BlueMapAPI api, ServerLevel level) {
		Optional<BlueMapWorld> world = api.getWorld(level);
		if (world.isPresent()) {
			return world;
		}
		world = api.getWorld(level.dimension());
		if (world.isPresent()) {
			return world;
		}
		return api.getWorld(level.dimension().location().toString());
	}

	private static void write(MinecraftServer server, BlueMapMap map, List<Province> provinces) {
		MarkerSet set = map.getMarkerSets().get(SET_ID);
		if (provinces.isEmpty()) {
			if (set != null) {
				removeOwned(set);
				if (set.getMarkers().isEmpty()) {
					map.getMarkerSets().remove(SET_ID);
				}
			}
			return;
		}
		if (set == null) {
			set = new MarkerSet(Language.getInstance().getOrDefault("screen.nomos-city.list"), true, false);
			map.getMarkerSets().put(SET_ID, set);
		}
		Set<String> live = new HashSet<>();
		for (Province province : provinces) {
			putTerritory(server, set, live, province);
			String poiKey = PREFIX + "poi:" + province.id();
			live.add(poiKey);
			set.put(poiKey, poi(province));
		}
		List<String> stale = new ArrayList<>();
		for (String key : set.getMarkers().keySet()) {
			if (key.startsWith(PREFIX) && !live.contains(key)) {
				stale.add(key);
			}
		}
		for (String key : stale) {
			set.remove(key);
		}
	}

	private static void removeOwned(MarkerSet set) {
		List<String> owned = new ArrayList<>();
		for (String key : set.getMarkers().keySet()) {
			if (key.startsWith(PREFIX)) {
				owned.add(key);
			}
		}
		for (String key : owned) {
			set.remove(key);
		}
	}

	private static void putTerritory(MinecraftServer server, MarkerSet set, Set<String> live, Province province) {
		List<ClaimOutline.Rect> rects = territory(province);
		String areaKey = PREFIX + "area:" + province.id();
		live.add(areaKey);
		set.put(areaKey, fill(server, province, shape(rects.get(0))));
		int index = 0;
		for (long chunk : province.chunks()) {
			String key = PREFIX + "chunk:" + province.id() + ":" + ClaimChunks.x(chunk) + ":" + ClaimChunks.z(chunk);
			live.add(key);
			set.put(key, fill(server, province, shape(rects.get(1 + index))));
			index++;
		}
		int line = 0;
		for (ClaimOutline.Loop loop : ClaimOutline.loops(rects)) {
			String key = PREFIX + "line:" + province.id() + ":" + line++;
			live.add(key);
			set.put(key, outline(server, province, loop));
		}
	}

	private static List<ClaimOutline.Rect> territory(Province province) {
		List<ClaimOutline.Rect> rects = new ArrayList<>();
		double x = province.pos().getX() + 0.5;
		double z = province.pos().getZ() + 0.5;
		double radius = province.radius();
		rects.add(new ClaimOutline.Rect(x - radius, z - radius, x + radius, z + radius));
		for (long chunk : province.chunks()) {
			double minX = ClaimChunks.x(chunk) * 16.0;
			double minZ = ClaimChunks.z(chunk) * 16.0;
			rects.add(new ClaimOutline.Rect(minX, minZ, minX + 16.0, minZ + 16.0));
		}
		return rects;
	}

	private static Shape shape(ClaimOutline.Rect rect) {
		return Shape.createRect(rect.minX(), rect.minZ(), rect.maxX(), rect.maxZ());
	}

	private static ShapeMarker fill(MinecraftServer server, Province province, Shape shape) {
		ShapeMarker marker = new ShapeMarker("", shape, province.pos().getY());
		Color color = color(server, province);
		marker.setLineColor(new Color(0, 0, 0, 0F));
		marker.setFillColor(withAlpha(color, 0.28F));
		marker.setLineWidth(0);
		marker.setDepthTestEnabled(false);
		marker.setDetail(detail(province));
		marker.setListed(false);
		marker.setMinDistance(0);
		marker.setMaxDistance(1_000_000);
		return marker;
	}

	private static ShapeMarker outline(MinecraftServer server, Province province, ClaimOutline.Loop loop) {
		Shape.Builder builder = Shape.builder();
		for (double[] point : loop.points()) {
			builder.addPoint(new Vector2d(point[0], point[1]));
		}
		ShapeMarker marker = new ShapeMarker("", builder.build(), province.pos().getY());
		Color color = color(server, province);
		marker.setLineColor(color);
		marker.setFillColor(new Color(color.getRed(), color.getGreen(), color.getBlue(), 0F));
		marker.setLineWidth(2);
		marker.setDepthTestEnabled(false);
		marker.setDetail(detail(province));
		marker.setListed(false);
		marker.setMinDistance(0);
		marker.setMaxDistance(1_000_000);
		return marker;
	}

	private static POIMarker poi(Province province) {
		String label = label(province);
		POIMarker marker = new POIMarker(label, new Vector3d(
			province.pos().getX() + 0.5,
			province.pos().getY() + 1.0,
			province.pos().getZ() + 0.5
		));
		marker.setDetail(detail(province));
		marker.setIcon(levelIcon(province.level()), 16, 16);
		marker.setMinDistance(0);
		marker.setMaxDistance(1_000_000);
		return marker;
	}

	private static String label(Province province) {
		Language language = Language.getInstance();
		String levelName = language.getOrDefault(ProvinceService.levelKey(province.level()));
		String name;
		if (!province.name().isEmpty()) {
			name = province.name();
		} else {
			name = language.getOrDefault("gui.nomos-city.unclaimed")
				+ " (" + province.pos().getX() + ", " + province.pos().getZ() + ")";
		}
		return escape(name) + " · " + escape(levelName);
	}

	private static String levelIcon(int level) {
		int clamped = Math.floorMod(level, 6);
		if (level < 0 || level > 5) {
			clamped = 0;
		}
		String body = switch (clamped) {
			case 1 -> "<path d='M6 18 L16 8 L26 18 V28 H6 Z' fill='#2F6F4E'/>";
			case 2 -> "<rect x='14' y='6' width='4' height='20' fill='#8C5A2B'/><rect x='8' y='8' width='16' height='4' fill='#C4A574'/>";
			case 3 -> "<path d='M4 16 H10 V8 H14 V16 H18 V8 H22 V16 H28 V28 H4 Z' fill='#7A7E86'/>";
			case 4 -> "<rect x='12' y='4' width='8' height='24' fill='#3D5A99'/><rect x='8' y='20' width='16' height='8' fill='#2C3E66'/>";
			case 5 -> "<path d='M6 20 L10 10 L16 18 L22 8 L26 20 Z' fill='#B8860B'/>";
			default -> "<circle cx='16' cy='16' r='8' fill='#8A8A8A'/>";
		};
		String xml = "<svg xmlns='http://www.w3.org/2000/svg' width='32' height='32'>" + body + "</svg>";
		return "data:image/svg+xml," + URLEncoder.encode(xml, StandardCharsets.UTF_8).replace("+", "%20");
	}

	private static String detail(Province province) {
		Language language = Language.getInstance();
		String faction = province.faction().isEmpty() ? "\u2014" : escape(province.faction());
		String levelName = escape(language.getOrDefault(ProvinceService.levelKey(province.level())));
		String religion = escape(language.getOrDefault(province.religion().translationKey()));
		return line(language, "gui.nomos-city.faction", faction)
			+ line(language, "gui.nomos-city.level", province.level(), levelName)
			+ line(language, "gui.nomos-city.religion_line", religion)
			+ line(language, "gui.nomos-city.radius", province.radius());
	}

	private static String line(Language language, String key, Object... args) {
		return String.format(language.getOrDefault(key), args) + "<br>";
	}

	private static Color color(MinecraftServer server, Province province) {
		if (!province.claimed()) {
			return new Color(0x6B, 0x7C, 0x89, 1F);
		}
		int rgb = NomosikiCompat.factionColorRgb(server, province.faction());
		if (rgb < 0) {
			rgb = FactionColors.of(province.faction());
		}
		return new Color((rgb >> 16) & 0xFF, (rgb >> 8) & 0xFF, rgb & 0xFF, 1F);
	}

	private static Color withAlpha(Color color, float alpha) {
		return new Color(color.getRed(), color.getGreen(), color.getBlue(), alpha);
	}

	private static String escape(String raw) {
		return raw.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;");
	}
}
