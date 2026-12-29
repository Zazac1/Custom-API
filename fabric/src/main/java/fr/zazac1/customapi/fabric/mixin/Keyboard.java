package fr.zazac1.customapi.fabric.mixin;

import fr.zazac1.customapi.fabric.*;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Screen.class)
public abstract class Keyboard {
    @Inject(method="keyPressed", at=@At("HEAD"), cancellable=true)
    private void customapiKeyboard(KeyEvent key, CallbackInfoReturnable<Boolean> ci) {
        if (key.hasControlDown() && key.hasShiftDown() && (key.shortcutKey() == 77 || key.shortcutKey() == 109)
                && Column.showList((Screen)(Object)this)) ci.setReturnValue(true);
    }
}
