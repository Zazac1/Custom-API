package fr.zazac1.customapi.fabric;

import fr.zazac1.customapi.Registry;
import fr.zazac1.customapi.Registry.*;
import fr.zazac1.customapi.menu.Shortcuts;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.*;
import java.util.*;

public final class ClientApi implements ClientModInitializer {
    public interface Host { Shortcuts customapiView(); }
    private static Registry<Screen> registry;
    private static long epoch;

    @Override public void onInitializeClient() {
        var loader = FabricLoader.getInstance();
        Map<String,String> installed = new HashMap<>();
        loader.getAllMods().forEach(mod -> installed.put(mod.getMetadata().getId(),
                mod.getMetadata().getVersion().getFriendlyString()));
        List<Descriptor<Screen>> entries = new ArrayList<>();
        Set<String> failed = new HashSet<>();
        for (var entry : loader.getEntrypointContainers("customapi:client_v1", Provider.class)) {
            String id = entry.getProvider().getMetadata().getId();
            try {
                var descriptor = entry.getEntrypoint().describe(id, installed.get(id));
                if (!id.equals(descriptor.id())) throw new IllegalArgumentException("Invalid owner");
                entries.add(descriptor);
            } catch (RuntimeException | LinkageError error) {
                failed.add(id);
                System.getLogger("Custom API").log(System.Logger.Level.WARNING, "Invalid provider " + id, error);
            }
        }
        registry = new Registry<>(installed, entries, failed);
        System.getLogger("Custom API").log(System.Logger.Level.INFO, "Custom API modules " + registry.modules().keySet());
    }
    public static Registry<Screen> registry() { return Objects.requireNonNull(registry, "Client not ready"); }
    public static Optional<Shortcuts> view(Screen screen) {
        return screen instanceof Host host ? Optional.ofNullable(host.customapiView()) : Optional.empty();
    }
    public static Shortcuts begin(Screen screen) {
        if (registry == null || registry.modules().isEmpty()) return null;
        if (screen instanceof PauseScreen pause && !pause.showsPauseMenu()) return null;
        return new Shortcuts(registry, screen instanceof TitleScreen ? Shortcuts.Surface.TITLE : Shortcuts.Surface.PAUSE, ++epoch);
    }
    public static Context context(Screen screen) {
        Scope scope = screen instanceof TitleScreen ? Scope.TITLE :
                Minecraft.getInstance().hasSingleplayerServer() ? Scope.LOCAL : Scope.REMOTE;
        return new Context(scope, Map.of());
    }
}
