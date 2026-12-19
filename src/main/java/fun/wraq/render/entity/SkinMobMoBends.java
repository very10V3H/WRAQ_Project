package fun.wraq.render.entity;

import dev.kosmx.playerAnim.api.layered.IAnimation;
import dev.kosmx.playerAnim.api.layered.ModifierLayer;
import dev.kosmx.playerAnim.api.layered.modifier.AbstractFadeModifier;
import dev.kosmx.playerAnim.core.util.Ease;
import dev.kosmx.playerAnim.minecraftApi.PlayerAnimationRegistry;
import fun.wraq.common.registry.ModEntityType;
import fun.wraq.common.util.Utils;
import fun.wraq.entities.entities.skinmob.PlainieMob;
import fun.wraq.entities.entities.skinmob.VmdSkinMonster;
import fun.wraq.process.func.DelayOperationWithAnimation;
import goblinbob.mobends.api.addon.AddonAnimationRegistry;
import goblinbob.mobends.api.addon.Addons;
import goblinbob.mobends.api.addon.IAddon;
import goblinbob.mobends.core.bender.DefaultEntityBender;
import goblinbob.mobends.core.client.MoBendsRenderContext;
import goblinbob.mobends.core.configuration.CoreClientConfig;
import goblinbob.mobends.standard.client.renderer.entity.mutated.BipedRenderer;
import goblinbob.mobends.standard.data.CustomNpcData;
import goblinbob.mobends.standard.mutators.CustomNpcMutator;
import goblinbob.mobends.standard.previewer.BipedPreviewer;
import net.minecraft.world.entity.LivingEntity;

/** AI-Generated, 2026-12-18 */
public final class SkinMobMoBends implements IAddon {
    public static void register() {
        Addons.registerAddon(Utils.MOD_ID, new SkinMobMoBends());
    }

    @Override
    public String getDisplayName() {
        return "VMD";
    }

    @Override
    public void registerContent(AddonAnimationRegistry registry) {
        String entityId = ModEntityType.SKIN_MONSTER.getId().toString();
        var bender = new DefaultEntityBender<>(entityId, entityId, "entity.vmd.skin_monster",
                VmdSkinMonster.class, Data::new, CustomNpcMutator::new, new BipedRenderer<>(), new BipedPreviewer<>(),
                new String[]{"walk", "sprint", "jump", "fall", "swim", "climb", "ride"},
                "head", "body", "leftArm", "rightArm", "leftForeArm", "rightForeArm",
                "leftLeg", "rightLeg", "leftForeLeg", "rightForeLeg");
        bender.setCoversSubclasses(true);
        bender.setAnimate(CoreClientConfig.getInstance().isEntityAnimated(bender.getKey()));
        registry.registerEntity(bender);
    }

    static boolean isRendering(LivingEntity entity) {
        var mutator = MoBendsRenderContext.getCurrentBipedMutator();
        return MoBendsRenderContext.getCurrentEntity() == entity && mutator != null
                && mutator.shouldRenderCustom();
    }

    public static IAnimation heldItemAction(LivingEntity entity) {
        var mutator = MoBendsRenderContext.getCurrentBipedMutator();
        if (mutator != null && mutator.getRenderData() instanceof Data data && data.getEntity() == entity) {
            return data.getAction();
        }
        return null;
    }

    /** AI-Generated, 2026-12-18 */
    public static final class Data extends CustomNpcData<VmdSkinMonster> {
        private static final int PLAINIE_BLEND_TICKS = 2;
        private String actionId = "";
        private int actionSequence;
        private int lastActionTick;
        private IAnimation action;

        public Data(VmdSkinMonster entity) {
            super(entity);
        }

        public IAnimation getAction() {
            VmdSkinMonster entity = getEntity();
            String id = entity.getActionId();
            int sequence = entity.getActionSeq();
            int tick = entity.tickCount;
            if (!id.equals(actionId) || sequence != actionSequence) {
                actionId = id;
                actionSequence = sequence;
                lastActionTick = tick;
                var key = id.isEmpty() ? null : HumanoidActionAnimator.resolveLocation(id);
                var data = key == null ? null : PlayerAnimationRegistry.getAnimation(key);
                IAnimation incoming = data == null ? null : new LocomotionActionAnimation(data, entity, true,
                        !DelayOperationWithAnimation.Animation.rolling.equals(key.getPath()));
                if (entity instanceof PlainieMob && action != null && action.isActive()) {
                    // 从当前动作接到下一招或移动姿态，保留动作序号和出手帧。
                    var fade = AbstractFadeModifier.standardFadeIn(PLAINIE_BLEND_TICKS, Ease.INOUTQUAD);
                    fade.setBeginAnimation(action);
                    var layer = new ModifierLayer<>(incoming);
                    layer.addModifierLast(fade);
                    incoming = layer;
                }
                action = incoming;
            }
            if (action == null) {
                return null;
            }
            while (lastActionTick < tick && action.isActive()) {
                ++lastActionTick;
                action.tick();
            }
            return action.isActive() ? action : null;
        }
    }
}
