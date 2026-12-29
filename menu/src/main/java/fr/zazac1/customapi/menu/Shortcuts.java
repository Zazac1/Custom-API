package fr.zazac1.customapi.menu;

import fr.zazac1.customapi.Key;
import fr.zazac1.customapi.Registry;
import fr.zazac1.customapi.Registry.*;
import java.util.*;

/** One generation is owned by one screen instance. Only acknowledged modules may be drawn. */
public final class Shortcuts {
    public static final int SIZE = 20, ICON = 16, STEP = 24;
    private static final List<String> ORDER = List.of("customrecipe", "customloottables",
            "mp3musicdiscs", "custombiomes", "customdimensions", "customtrades");
    public enum Surface { TITLE, PAUSE }
    public enum Kind { BUTTON, MOD_MENU, KEYBOARD, HIDDEN }
    public record Rect(int x, int y, int width, int height) {
        public boolean overlaps(Rect other) {
            return x < other.x + other.width && x + width > other.x &&
                    y < other.y + other.height && y + height > other.y;
        }
    }
    public record Destination(Kind kind, Optional<Rect> bounds, State state, long generation) {}

    private final Registry<?> registry;
    private final Surface surface;
    private final long generation;
    private final Set<String> owners = new HashSet<>();
    private boolean sealed;
    private Map<Key,Destination> view = Map.of();

    public Shortcuts(Registry<?> registry, Surface surface, long generation) {
        this.registry = registry;
        this.surface = surface;
        this.generation = generation;
    }

    public long generation() { return generation; }
    public Surface surface() { return surface; }

    /** Idempotent receipt for both click target and rendering, including intentional hiding. */
    public boolean claim(String module, Surface expected, long epoch) {
        if (surface != expected || epoch != generation) return false;
        if (sealed) return owners.contains(module);
        var descriptor = registry.modules().get(module);
        if (descriptor == null || descriptor.action() == null) return false;
        owners.add(module);
        return true;
    }

    public Optional<Destination> destination(Key action) { return Optional.ofNullable(view.get(action)); }

    private int rank(String id) {
        int canonical = ORDER.indexOf(id);
        return canonical >= 0 ? (canonical + 1) * 100 : registry.modules().get(id).order();
    }

    public Map<Key,Destination> layout(int width, int height, Context context, boolean modMenu,
                                       Collection<Rect> reserved) {
        sealed = true;
        Map<Key,Destination> next = new LinkedHashMap<>();
        int y = height - (surface == Surface.TITLE ? 40 : 28);
        for (String id : owners.stream().sorted(Comparator.comparingInt(this::rank).thenComparing(id -> id)).toList()) {
            var module = registry.modules().get(id);
            State state = registry.availability(module.action(), context);
            Kind kind = Kind.HIDDEN;
            Rect slot = null;
            if (state == State.READY) {
                boolean routed = false;
                if (surface == Surface.TITLE && modMenu) {
                    try { routed = module.modMenuReady().getAsBoolean(); }
                    catch (RuntimeException | LinkageError unavailable) { routed = false; }
                }
                if (routed) kind = Kind.MOD_MENU;
                else {
                    kind = Kind.KEYBOARD;
                    while (width >= 28 && y >= 0) {
                        Rect candidate = new Rect(width - 28, y, SIZE, SIZE);
                        y -= STEP;
                        if (reserved.stream().noneMatch(candidate::overlaps)) {
                            kind = Kind.BUTTON;
                            slot = candidate;
                            break;
                        }
                    }
                }
            }
            next.put(module.action(), new Destination(kind, Optional.ofNullable(slot), state, generation));
        }
        view = Collections.unmodifiableMap(next);
        return view;
    }
}
