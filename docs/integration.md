# Fabric client integration

Compile against the matching Custom API JAR with `compileOnly` (or `clientCompileOnly` for a separate client source set). Keep the library separate at runtime. Use a single resolved copy. If your mod cannot run without it, declare a compatible required dependency instead.

## Register a client provider

Merge these entries into the provider mod’s `fabric.mod.json`.

```json
{
  "entrypoints": {
    "customapi:client_v1": ["example.client.MenuBridge"]
  },
  "suggests": { "customapi": "*" }
}
```

Keep the bridge in a dedicated client class. The loader supplies your actual mod ID and version. The following example assumes a local editor called `HomeScreen`, a translated `example.open` label, and a 16 × 16 square texture in your resources.

```java
package example.client;

import fr.zazac1.customapi.Key;
import fr.zazac1.customapi.Registry.*;
import fr.zazac1.customapi.fabric.ClientApi;
import fr.zazac1.customapi.fabric.Provider;
import fr.zazac1.customapi.menu.Shortcuts.Surface;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import java.util.List;

public final class MenuBridge implements Provider {
    public Descriptor<Screen> describe(String id, String version) {
        return new Descriptor<>(id, version, id + ".open",
            new Key(id, "textures/gui/pause_button.png"), 700,
            new Key(id, "home"), () -> false,
            ctx -> ctx.scope() == Scope.REMOTE ? State.DENIED : State.READY,
            (parent, ctx) -> new HomeScreen(parent, ctx.scope() == Scope.TITLE),
            List.of());
    }

    static boolean claim(Screen screen) {
        var surface = screen instanceof TitleScreen ? Surface.TITLE : Surface.PAUSE;
        return ClientApi.view(screen)
            .map(view -> view.claim("example", surface, view.generation()))
            .orElse(false);
    }
}
```

Register one descriptor per owner. The access callback should be quick and free of side effects. Keep the parent and recheck the selected world and permissions when opening the editor. A Mod Menu integration may return its verified route availability from the boolean supplier. Never construct an editor to probe availability.

## Delegate both button and rendering

Keep this guard in a separate class with no API types in its signatures. Call it from the title and pause screen initialization hooks, normally at TAIL with injection order 1000. Save the result for this screen initialization. A true receipt suppresses both your local widget and any separate icon rendering. Keep both when it returns false.

```java
static boolean delegated(net.minecraft.client.gui.screens.Screen screen) {
    var mod = net.fabricmc.loader.api.FabricLoader.getInstance().getModContainer("customapi");
    if (mod.isEmpty()) return false;
    var meta = mod.get().getMetadata();
    var protocol = meta.getCustomValue("customapi:protocol");
    if (!meta.getVersion().getFriendlyString().startsWith("1.") || protocol == null
        || protocol.getType() != net.fabricmc.loader.api.metadata.CustomValue.CvType.NUMBER
        || protocol.getAsNumber().doubleValue() != 1) return false;
    try { return MenuBridge.claim(screen); }
    catch (LinkageError | RuntimeException unavailable) { return false; }
}
```

After layout, query `view.destination(new Key("example", "home"))` for the real button rectangle or the Mod Menu, keyboard or hidden route. Recheck after a resize. A denied operation must stay denied.

## Optional services

Use `ClientApi.registry().resolve(provider, service, version, operation, context)` to request a declared client service. Check the returned state before reading its value. Missing, incompatible, pending, denied and empty results have different meanings. Avoid references to classes from other optional providers. Keep network validation and authoritative permissions in the mod that owns the data.

Test with the library present, removed and incompatible. Repeat with the partner mod absent, with and without Mod Menu, at the title screen and in a disposable world. Confirm parent identity and the original GUI scale on return.
