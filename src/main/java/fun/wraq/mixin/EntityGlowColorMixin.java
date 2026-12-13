package fun.wraq.mixin;

import fun.wraq.render.fist.ClientColoredGlow;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * AI-Generated, 2026-12-13
 * 「自定义彩色发光」的客户端 mixin：让原版发光管线（outline buffer + entity_outline 后处理）
 * 对收到 {@code ColoredGlowS2CPacket} 的玩家生效，从而得到细描边、穿墙、精确色，
 * 且没有收到包的玩家完全看不到。
 * <p>
 * 只改两个只读查询：
 * <ul>
 *     <li>{@code Entity#isCurrentlyGlowing()}：有记录就返回 true，触发原版描边渲染；</li>
 *     <li>{@code Entity#getTeamColor()}：返回记录里的 0xRRGGBB，原版用它给描边着色。</li>
 * </ul>
 * 两个注入都只在客户端世界生效（{@code level.isClientSide}），服务端行为完全不变。
 */
@Mixin(Entity.class)
public class EntityGlowColorMixin {

    @Inject(method = "isCurrentlyGlowing", at = @At("HEAD"), cancellable = true)
    private void vmd$isCurrentlyGlowing(CallbackInfoReturnable<Boolean> cir) {
        Entity self = (Entity) (Object) this;
        if (self.level() == null || !self.level().isClientSide) {
            return;
        }
        if (ClientColoredGlow.get(self.getId()) != null) {
            cir.setReturnValue(true);
        }
    }

    @Inject(method = "getTeamColor", at = @At("HEAD"), cancellable = true)
    private void vmd$getTeamColor(CallbackInfoReturnable<Integer> cir) {
        Entity self = (Entity) (Object) this;
        if (self.level() == null || !self.level().isClientSide) {
            return;
        }
        ClientColoredGlow.Entry entry = ClientColoredGlow.get(self.getId());
        if (entry != null) {
            cir.setReturnValue(entry.rgb() & 0xFFFFFF);
        }
    }
}
