package fun.wraq.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.biome.Biome;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import sereneseasons.season.SeasonHooks;

/** 地表积雪和水面结冰仍需满足该位置的原版温度条件。 */
@Mixin(value = SeasonHooks.class, remap = false)
public abstract class SereneSeasonsSnowAndIceMixin {
    @Inject(method = "shouldSnowHook", at = @At("HEAD"), cancellable = true)
    private static void vmd$preventSeasonalSnowLayers(Biome biome, LevelReader level, BlockPos pos,
                                                     CallbackInfoReturnable<Boolean> cir) {
        if (biome.warmEnoughToRain(pos)) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "shouldFreezeWarmEnoughToRainHook", at = @At("HEAD"), cancellable = true)
    private static void vmd$preventSeasonalIce(Biome biome, BlockPos pos, LevelReader level,
                                              CallbackInfoReturnable<Boolean> cir) {
        if (biome.warmEnoughToRain(pos)) {
            cir.setReturnValue(true);
        }
    }
}
