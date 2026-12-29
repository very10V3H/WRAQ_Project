package fun.wraq.mixin;

import fun.wraq.commands.ClientTimeCommand;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.level.LevelTimeAccess;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(ClientLevel.class)
public abstract class ClientLevelTimeMixin implements LevelTimeAccess {
    // 覆盖客户端继承的时间角度计算，天空、云层、雾和光照贴图共用这个角度。
    @Override
    public float getTimeOfDay(float partialTick) {
        ClientLevel level = (ClientLevel) (Object) this;
        return level.dimensionType().timeOfDay(ClientTimeCommand.displayTime(level));
    }
}
