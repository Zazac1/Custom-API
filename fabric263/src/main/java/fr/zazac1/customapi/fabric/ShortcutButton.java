package fr.zazac1.customapi.fabric;

import fr.zazac1.customapi.Key;
import fr.zazac1.customapi.menu.Shortcuts.Rect;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.*;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;


/** A single widget owns both passes. Clearing or hiding it cannot leave a detached icon. */
public final class ShortcutButton extends Button {
    public final Key action;
    private final Identifier texture;

    public ShortcutButton(Key action, Rect slot, Component label, Key icon, Runnable open) {
        super(slot.x(), slot.y(), slot.width(), slot.height(), label, b -> open.run(), DEFAULT_NARRATION);
        this.action = action;
        setTooltip(Tooltip.create(label));
        // TitleScreen may precede the binding of item components. No ItemStack here.
        String path = icon.path().startsWith("textures/") ? icon.path() : "textures/item/"+icon.path()+".png";
        Identifier id = Identifier.fromNamespaceAndPath(icon.namespace(), path);
        texture = path.endsWith(".png") && Minecraft.getInstance().getResourceManager().getResource(id).isPresent()
                ? id : Identifier.fromNamespaceAndPath("minecraft","textures/item/paper.png");
    }

    public static boolean shown(AbstractWidget widget) { return widget.visible; }

    @Override protected void extractContents(GuiGraphicsExtractor graphics, int x, int y, float delta) {
        extractDefaultSprite(graphics);
        graphics.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED, texture,
                    getX()+2, getY()+2, 0, 0, 16, 16, 16, 16);
    }
}
