package fr.zazac1.customapi.fabric.mixin;

import fr.zazac1.customapi.fabric.*;
import fr.zazac1.customapi.menu.Shortcuts;
import net.minecraft.client.gui.screens.*;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({TitleScreen.class, PauseScreen.class})
public abstract class Menus extends Screen implements ClientApi.Host {
    @Unique private Column customapiColumn;
    protected Menus(Component title) { super(title); }
    @Override public Shortcuts customapiView() { return customapiColumn == null ? null : customapiColumn.view(); }

    @Inject(method="init()V", at=@At("HEAD"), order=500)
    private void customapiBegin(CallbackInfo ci) {
        var view = ClientApi.begin(this);
        customapiColumn = view == null ? null : new Column(this, view);
    }

    @Inject(method={"init()V","tick()V"}, at=@At("TAIL"), order=1500)
    private void customapiFinish(CallbackInfo ci) {
        if (customapiColumn != null)
            customapiColumn.refresh(button -> addRenderableWidget(button), button -> removeWidget(button));
    }
}
