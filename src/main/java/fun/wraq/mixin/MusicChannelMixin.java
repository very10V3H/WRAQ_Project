package fun.wraq.mixin;

import fun.wraq.process.system.bgm.InventoryMusic;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.ChannelAccess;
import net.minecraft.client.sounds.SoundEngine;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Map;

@Mixin(SoundEngine.class)
public abstract class MusicChannelMixin {
    @Shadow @Final private Map<SoundInstance, ChannelAccess.ChannelHandle> instanceToChannel;

    // SoundManager.pause() pauses every channel. Only control the inventory player's channel.
    @Inject(method = "tick", at = @At("TAIL"))
    private void wraq$musicTick(boolean paused, CallbackInfo ci) {
        SoundInstance sound = InventoryMusic.currentSound();
        if (sound != null) InventoryMusic.tick(instanceToChannel.get(sound), paused);
    }
}
