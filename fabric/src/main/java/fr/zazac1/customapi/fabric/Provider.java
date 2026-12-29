package fr.zazac1.customapi.fabric;

import fr.zazac1.customapi.Registry.Descriptor;
import net.minecraft.client.gui.screens.Screen;

/** Custom Fabric entrypoint customapi:client_v1. No instance is requested without the companion. */
public interface Provider {
    Descriptor<Screen> describe(String id, String version);
}
