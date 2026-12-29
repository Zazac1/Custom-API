package fr.zazac1.customapi.fabric;

import fr.zazac1.customapi.Key;
import fr.zazac1.customapi.menu.Shortcuts;
import fr.zazac1.customapi.menu.Shortcuts.*;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.*;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import java.util.*;
import java.util.function.Consumer;

public final class Column {
    private final Screen parent;
    private final Shortcuts view;
    private final List<ShortcutButton> buttons = new ArrayList<>();
    private Map<Key,Destination> last = Map.of();
    public Column(Screen parent, Shortcuts view) { this.parent = parent; this.view = view; }
    public Shortcuts view() { return view; }

    public void refresh(Consumer<ShortcutButton> add, Consumer<ShortcutButton> remove) {
        List<Rect> reserved = new ArrayList<>();
        for (var child : parent.children())
            if (child instanceof AbstractWidget w && !(w instanceof ShortcutButton) && ShortcutButton.shown(w))
                reserved.add(new Rect(w.getX(), w.getY(), w.getWidth(), w.getHeight()));
        var next = view.layout(parent.width, parent.height, ClientApi.context(parent),
                FabricLoader.getInstance().isModLoaded("modmenu"), reserved);
        if (next.equals(last) && parent.children().containsAll(buttons)) return;
        Key focus = parent.getFocused() instanceof ShortcutButton b ? b.action : null;
        buttons.forEach(remove);
        buttons.clear();
        next.forEach((action, dest) -> dest.bounds().ifPresent(rect -> {
            var module = ClientApi.registry().modules().get(action.namespace());
            ShortcutButton button = new ShortcutButton(action, rect, label(action), module.icon(), () -> open(parent, action));
            add.accept(button);
            buttons.add(button);
            if (action.equals(focus)) parent.setFocused(button);
        }));
        last = next;
    }

    private static Component label(Key action) {
        var module = ClientApi.registry().modules().get(action.namespace());
        String fallback = FabricLoader.getInstance().getModContainer(module.id()).orElseThrow().getMetadata().getName();
        return Component.translatableWithFallback(module.displayName(), fallback);
    }

    private static void open(Screen parent, Key action) {
        var result = ClientApi.registry().open(action, parent, ClientApi.context(parent));
        result.value().ifPresent(Minecraft.getInstance().gui::setScreen);
    }

    public static boolean showList(Screen parent) {
        var frame = ClientApi.view(parent).orElse(null);
        if (frame == null) return false;
        var actions = ClientApi.registry().modules().values().stream().map(m -> m.action()).filter(Objects::nonNull)
                .filter(key -> frame.destination(key).map(d -> d.kind() != Kind.HIDDEN).orElse(false)).toList();
        if (actions.isEmpty()) return false;
        Minecraft.getInstance().gui.setScreen(new Screen(Component.literal("Custom API")) {
            int page;
            @Override protected void init() {
                int count = Math.max(1, (height - 36) / 24);
                page = Math.min(page, (actions.size()-1)/count);
                for (int i = 0; i < count && i + page*count < actions.size(); i++) {
                    Key key = actions.get(page*count + i);
                    addRenderableWidget(Button.builder(label(key), b -> open(parent, key))
                            .bounds(width/2 - 100, 4+i*24, 200, 20).build());
                }
                if (actions.size() > count)
                    addRenderableWidget(Button.builder(Component.literal("→"), b -> {
                        page = (page + 1) % ((actions.size()-1)/count+1);
                        rebuildWidgets();
                    }).bounds(width/2 + 76, height-26, 24, 20).build());
                addRenderableWidget(Button.builder(Component.translatable("gui.back"), b -> onClose())
                        .bounds(width/2 - 100, height-26, 172, 20).build());
            }
            @Override public void onClose() { minecraft.gui.setScreen(parent); }
        });
        return true;
    }
}
