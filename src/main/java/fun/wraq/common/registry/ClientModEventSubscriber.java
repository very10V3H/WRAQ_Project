package fun.wraq.common.registry;

import fun.wraq.common.util.ClientUtils;
import fun.wraq.common.util.Utils;
import fun.wraq.common.util.struct.SkillImage;
import fun.wraq.entities.entities.Civil.CivilRender;
import fun.wraq.entities.entities.SakuraMob.SakuraMobRender;
import fun.wraq.entities.entities.SoraSword.SoraRedSwordAirRender;
import fun.wraq.entities.entities.SoraSword.SoraSwordAirRender;
import fun.wraq.entities.entities.GraySlime.GraySlimeRenderer;
import fun.wraq.entities.entities.SaplingSprite.SaplingSpriteRenderer;
import fun.wraq.entities.entities.skinmob.PlainieFollower;
import fun.wraq.entities.entities.skinmob.IceKnight;
import fun.wraq.entities.entities.skinmob.PlainieMob;
import fun.wraq.entities.entities.skinmob.VmdSkinMonster;
import fun.wraq.entities.render.*;
import fun.wraq.process.func.guide.waypoint.WaypointHud;
import fun.wraq.process.system.entrustment.mob.MobKillEntrustmentHud;
import fun.wraq.process.system.skill.skillv2.SkillV2Hud;
import fun.wraq.process.system.teamInstance.NewTeamInstanceHud;
import fun.wraq.render.hud.main.*;
import fun.wraq.render.hud.ManaHud;
import fun.wraq.render.entity.SkinMobRenderer;
import fun.wraq.render.entity.DreadQueenPreviewRenderer;
import fun.wraq.render.entity.MoonMirrorRenderer;
import fun.wraq.render.entity.PlainRingRenderer;
import top.theillusivec4.curios.api.client.CuriosRendererRegistry;
import fun.wraq.render.entity.FrostIcicleRenderer;
import fun.wraq.render.entity.SkinMobMoBends;
import fun.wraq.render.entity.VmdStandingNpcRenderer;
import fun.wraq.render.particles.*;
import fun.wraq.render.toolTip.AttributeTooltip;
import fun.wraq.render.toolTip.NewTooltip;
import fun.wraq.render.toolTip.TraditionalTooltip;
import net.minecraft.client.renderer.entity.EntityRenderers;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.*;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

@Mod.EventBusSubscriber(modid = Utils.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
public class ClientModEventSubscriber {
    @SubscribeEvent
    public static void OnClientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> CuriosRendererRegistry.register(ModItems.PLAIN_RING.get(), PlainRingRenderer::new));
        if (ModList.get().isLoaded("mobends")) {
            event.enqueueWork(SkinMobMoBends::register);
        }
        EntityRenderers.register(fun.wraq.common.registry.ModEntityType.SakuraMob.get(), SakuraMobRender::new);
        EntityRenderers.register(fun.wraq.common.registry.ModEntityType.Scarecrow.get(), ScarecrowRender::new);
        // AI-Generated, 2026-10-27 树苗精灵：渲染原版树苗方块模型
        EntityRenderers.register(fun.wraq.common.registry.ModEntityType.SAPLING_SPRITE.get(), SaplingSpriteRenderer::new);
        // 所有 ManaArrow EntityType 使用统一的程序化球体渲染器
        EntityRenderers.register(fun.wraq.common.registry.ModEntityType.NEW_ARROW_PLAIN.get(), ManaArrowSphereRenderer::new);
        EntityRenderers.register(fun.wraq.common.registry.ModEntityType.NEW_ARROW.get(), ManaArrowSphereRenderer::new);
        EntityRenderers.register(fun.wraq.common.registry.ModEntityType.NEW_ARROW_MAGMA.get(), ManaArrowSphereRenderer::new);
        EntityRenderers.register(fun.wraq.common.registry.ModEntityType.NEW_ARROW_WORLD.get(), ManaArrowSphereRenderer::new);
        EntityRenderers.register(fun.wraq.common.registry.ModEntityType.NEW_ARROW_NETHER.get(), ManaArrowSphereRenderer::new);
        EntityRenderers.register(fun.wraq.common.registry.ModEntityType.FIRE_WORK.get(), FireworkRender::new);
        EntityRenderers.register(fun.wraq.common.registry.ModEntityType.NEW_ARROW_SEA.get(), ManaArrowSphereRenderer::new);
        EntityRenderers.register(fun.wraq.common.registry.ModEntityType.NEW_ARROW_SAKURA.get(), ManaArrowSphereRenderer::new);
        EntityRenderers.register(fun.wraq.common.registry.ModEntityType.NEW_ARROW_SNOW.get(), ManaArrowSphereRenderer::new);
        EntityRenderers.register(fun.wraq.common.registry.ModEntityType.METEORITE.get(), MeteoriteRender::new);
        EntityRenderers.register(fun.wraq.common.registry.ModEntityType.SWORD_AIR.get(), SwordAirRender::new);
        // AI-Generated, 2026-12-12 拳术「灵弹」临时球体渲染
        EntityRenderers.register(fun.wraq.common.registry.ModEntityType.SPIRIT_BULLET.get(),
                SpiritBulletRenderer::new);
        EntityRenderers.register(fun.wraq.common.registry.ModEntityType.SORA_SWORD_AIR.get(), SoraSwordAirRender::new);
        EntityRenderers.register(fun.wraq.common.registry.ModEntityType.SORA_RED_SWORD_AIR.get(), SoraRedSwordAirRender::new);
        EntityRenderers.register(fun.wraq.common.registry.ModEntityType.BLAZE_SWORD.get(), BlazeSwordRender::new);
        EntityRenderers.register(fun.wraq.common.registry.ModEntityType.CIVIL.get(), CivilRender::new);
        EntityRenderers.register(fun.wraq.common.registry.ModEntityType.GRAY_SLIME.get(), GraySlimeRenderer::new);
        // AI-Generated, 2026-10-17 玩家模型 NPC（替代 CustomNPCs）
        EntityRenderers.register(fun.wraq.common.registry.ModEntityType.VMD_STANDING_NPC.get(), VmdStandingNpcRenderer::new);


        ClientUtils.Demon_Image[1] = new SkillImage(0, 0, 0);
        ClientUtils.Demon_Image[2] = new SkillImage(0, 0, 0);
    }

    @SubscribeEvent
    public static void onRegisterRender(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(fun.wraq.common.registry.ModEntityType.HETITY.get(), MainBossRender::new);
        event.registerEntityRenderer(ModEntityType.Boss2.get(), Boss2Render::new);
        // AI-Generated, 2026-12-12 玩家皮肤怪物：SkinMobRenderer 是泛型类，用显式 lambda 满足类型推断
        event.registerEntityRenderer(ModEntityType.SKIN_MONSTER.get(),
                context -> new SkinMobRenderer<VmdSkinMonster>(context));
        // AI-Generated, 2026-12-12 Boss「普莱尼」：沿用同一套玩家模型渲染器，动作层（含移动循环）自动生效
        event.registerEntityRenderer(ModEntityType.PLAINIE.get(),
                context -> new SkinMobRenderer<PlainieMob>(context));
        event.registerEntityRenderer(ModEntityType.MOON_MIRROR.get(), MoonMirrorRenderer::new);
        event.registerEntityRenderer(ModEntityType.DREAD_QUEEN_PREVIEW.get(), DreadQueenPreviewRenderer::new);
        event.registerEntityRenderer(ModEntityType.ICE_KNIGHT.get(),
                context -> new SkinMobRenderer<IceKnight>(context));
        event.registerEntityRenderer(ModEntityType.FROST_ICICLE.get(), FrostIcicleRenderer::new);
        // AI-Generated, 2026-12-12 「普莱尼信徒」：同一渲染器，0.3 倍缩放由 SkinMobRenderer#scale 读 SkinSource 完成
        event.registerEntityRenderer(ModEntityType.PLAINIE_FOLLOWER.get(),
                context -> new SkinMobRenderer<PlainieFollower>(context));
    }
    @SubscribeEvent
    public static void registerParticleFactories(final RegisterParticleProvidersEvent event) {
        event.registerSpriteSet(ModParticles.FIRST_PARTICLE.get(), FirstParticle.Provider::new);
        event.registerSpriteSet(ModParticles.BREAKDefence_MANA.get(), FirstParticle.Provider::new);
        event.registerSpriteSet(ModParticles.DAMAGE_MANA.get(), FirstParticle.Provider::new);
        event.registerSpriteSet(ModParticles.EFFECT_MANA.get(), FirstParticle.Provider::new);
        event.registerSpriteSet(ModParticles.GATHER_MANA.get(), FirstParticle.Provider::new);
        event.registerSpriteSet(ModParticles.KAZE_MANA.get(), FirstParticle.Provider::new);
        event.registerSpriteSet(ModParticles.LIGHTNING_MANA.get(), FirstParticle.Provider::new);
        event.registerSpriteSet(ModParticles.RANGE_MANA.get(), FirstParticle.Provider::new);
        event.registerSpriteSet(ModParticles.SNOW_MANA.get(), FirstParticle.Provider::new);
        event.registerSpriteSet(ModParticles.END_PARTICLE.get(), OneTickParticle.Provider::new);
        event.registerSpriteSet(ModParticles.BLACKFOREST.get(), OneTickParticle.Provider::new);
        event.registerSpriteSet(ModParticles.BLACKFOREST_RECALL.get(), FirstParticle.Provider::new);
        event.registerSpriteSet(ModParticles.FOREST.get(), OneTickParticle.Provider::new);
        event.registerSpriteSet(ModParticles.KAZE.get(), OneTickParticle.Provider::new);
        event.registerSpriteSet(ModParticles.LAKE.get(), OneTickParticle.Provider::new);
        event.registerSpriteSet(ModParticles.LIGHTNINGISLAND.get(), OneTickParticle.Provider::new);
        event.registerSpriteSet(ModParticles.LONG_LIGHTNINGISLAND.get(), FirstParticle.Provider::new);
        event.registerSpriteSet(ModParticles.EVOKER.get(), OneTickParticle.Provider::new);
        event.registerSpriteSet(ModParticles.NETHER.get(), OneTickParticle.Provider::new);
        event.registerSpriteSet(ModParticles.PLAIN.get(), OneTickParticle.Provider::new);
        event.registerSpriteSet(ModParticles.SEA.get(), OneTickParticle.Provider::new);
        event.registerSpriteSet(ModParticles.SKY.get(), OneTickParticle.Provider::new);
        event.registerSpriteSet(ModParticles.SNOW.get(), OneTickParticle.Provider::new);
        event.registerSpriteSet(ModParticles.SPIDER.get(), OneTickParticle.Provider::new);
        event.registerSpriteSet(ModParticles.VOLCANO.get(), OneTickParticle.Provider::new);
        event.registerSpriteSet(ModParticles.LONG_VOLCANO.get(), FirstParticle.Provider::new);
        event.registerSpriteSet(ModParticles.ENTROPY.get(), OneTickParticle.Provider::new);
        event.registerSpriteSet(ModParticles.LONG_ENTROPY.get(), FirstParticle.Provider::new);
        event.registerSpriteSet(ModParticles.BLADE0.get(), BigSizeParticle.Provider::new);
        event.registerSpriteSet(ModParticles.BLADE1.get(), BigSizeParticle.Provider::new);
        event.registerSpriteSet(ModParticles.TEST_CIRCLE.get(), BigSizeParticle.Provider::new);
        event.registerSpriteSet(ModParticles.BREAK_Defence.get(), OneTickBigSizeParticle.Provider::new);
        event.registerSpriteSet(ModParticles.MANA_BREAK_Defence.get(), OneTickBigSizeParticle.Provider::new);
        event.registerSpriteSet(ModParticles.SLOW_DOWN.get(), OneTickBigSizeParticle.Provider::new);
        event.registerSpriteSet(ModParticles.DAMAGE_DECREASE.get(), OneTickBigSizeParticle.Provider::new);
        event.registerSpriteSet(ModParticles.LONG_FOREST.get(), FirstParticle.Provider::new);
        event.registerSpriteSet(ModParticles.LONG_LAKE.get(), FirstParticle.Provider::new);
        event.registerSpriteSet(ModParticles.LONG_PLAIN.get(), FirstParticle.Provider::new);
        event.registerSpriteSet(ModParticles.LONG_SEA.get(), FirstParticle.Provider::new);
        event.registerSpriteSet(ModParticles.LONG_SKY.get(), FirstParticle.Provider::new);
        event.registerSpriteSet(ModParticles.LONG_SNOW.get(), FirstParticle.Provider::new);
        event.registerSpriteSet(ModParticles.LONG_SPIDER.get(), FirstParticle.Provider::new);
        event.registerSpriteSet(ModParticles.WORLD.get(), FirstParticle.Provider::new);
        event.registerSpriteSet(ModParticles.VOLCANO_TP.get(), F0Particle.Provider::new);
        event.registerSpriteSet(ModParticles.SPRING.get(), OneTickBigSizeParticle.Provider::new);
        event.registerSpriteSet(ModParticles.LONG_SPRING.get(), FirstParticle.Provider::new);
        event.registerSpriteSet(ModParticles.RED_SPELL.get(), OneTickParticle.Provider::new);
        event.registerSpriteSet(ModParticles.LONG_RED_SPELL.get(), FirstParticle.Provider::new);
        event.registerSpriteSet(ModParticles.WHITE_SPELL.get(), OneTickParticle.Provider::new);
        event.registerSpriteSet(ModParticles.YSR.get(), OneTickParticle.Provider::new);
        event.registerSpriteSet(ModParticles.YSR1.get(), OneTickParticle.Provider::new);
        event.registerSpriteSet(ModParticles.LiuliSpell.get(), OneTickParticle.Provider::new);
        event.registerSpriteSet(ModParticles.BIG.get(), BigSizeParticle.Provider::new);
        event.registerSpriteSet(ModParticles.PurpleIronBig.get(), BigSizeParticle.Provider::new);
        event.registerSpriteSet(ModParticles.PurpleIronOneTick.get(), OneTickParticle.Provider::new);

        event.registerSpriteSet(ModParticles.LifeElement.get(), OneTickMidSizeParticle.Provider::new);
        event.registerSpriteSet(ModParticles.WaterElement.get(), OneTickMidSizeParticle.Provider::new);
        event.registerSpriteSet(ModParticles.FireElement.get(), OneTickMidSizeParticle.Provider::new);
        event.registerSpriteSet(ModParticles.IceElement.get(), OneTickMidSizeParticle.Provider::new);
        event.registerSpriteSet(ModParticles.StoneElement.get(), OneTickMidSizeParticle.Provider::new);
        event.registerSpriteSet(ModParticles.LightningElement.get(), OneTickMidSizeParticle.Provider::new);
        event.registerSpriteSet(ModParticles.WindElement.get(), OneTickMidSizeParticle.Provider::new);

        event.registerSpriteSet(ModParticles.LifeElementParticle.get(), FirstParticle.Provider::new);
        event.registerSpriteSet(ModParticles.WaterElementParticle.get(), FirstParticle.Provider::new);
        event.registerSpriteSet(ModParticles.FireElementParticle.get(), FirstParticle.Provider::new);
        event.registerSpriteSet(ModParticles.IceElementParticle.get(), FirstParticle.Provider::new);
        event.registerSpriteSet(ModParticles.StoneElementParticle.get(), FirstParticle.Provider::new);
        event.registerSpriteSet(ModParticles.LightningElementParticle.get(), FirstParticle.Provider::new);
        event.registerSpriteSet(ModParticles.WindElementParticle.get(), FirstParticle.Provider::new);

        event.registerSpriteSet(ModParticles.LifeElement100TickParticle.get(), Element100TickParticle.Provider::new);
        event.registerSpriteSet(ModParticles.WaterElement100TickParticle.get(), Element100TickParticle.Provider::new);
        event.registerSpriteSet(ModParticles.FireElement100TickParticle.get(), Element100TickParticle.Provider::new);
        event.registerSpriteSet(ModParticles.IceElement100TickParticle.get(), Element100TickParticle.Provider::new);
        event.registerSpriteSet(ModParticles.StoneElement100TickParticle.get(), Element100TickParticle.Provider::new);
        event.registerSpriteSet(ModParticles.LightningElement100TickParticle.get(), Element100TickParticle.Provider::new);
        event.registerSpriteSet(ModParticles.WindElement100TickParticle.get(), Element100TickParticle.Provider::new);

        event.registerSpriteSet(ModParticles.LifeElement1TickParticle.get(), OneTickParticle.Provider::new);
        event.registerSpriteSet(ModParticles.WaterElement1TickParticle.get(), OneTickParticle.Provider::new);
        event.registerSpriteSet(ModParticles.FireElement1TickParticle.get(), OneTickParticle.Provider::new);
        event.registerSpriteSet(ModParticles.IceElement1TickParticle.get(), OneTickParticle.Provider::new);
        event.registerSpriteSet(ModParticles.StoneElement1TickParticle.get(), OneTickParticle.Provider::new);
        event.registerSpriteSet(ModParticles.LightningElement1TickParticle.get(), OneTickParticle.Provider::new);
        event.registerSpriteSet(ModParticles.WindElement1TickParticle.get(), OneTickParticle.Provider::new);

        event.registerSpriteSet(ModParticles.SoraSwordParticle.get(), FirstParticle.Provider::new);
    }

    @SubscribeEvent
    public static void registerGuiOverlays(RegisterGuiOverlaysEvent event) {
        // 护盾不再单独显示图标，改为血条上的白色护盾段（见 PlayerHealthHud / EntityHealthBarRenderer）
        event.registerBelowAll("mana", ManaHud.HUD_MANA);

        // 玩家主操作界面HUD
        event.registerAboveAll("buff_hud", BuffHud.HUD_ATTRIBUTE);
        event.registerAboveAll("player_self_attributes_hud", PlayerSelfAttributesHud.SELF_ATTRIBUTES_HUD);
        event.registerAboveAll("player_health_hud", PlayerHealthHud.PLAYER_HEALTH_HUD);
        event.registerAboveAll("exp_bar_hud", ExpBarHud.XP_BAR_HUD);
        event.registerAboveAll("mob_attributes_hud", MobAttributesHud.MOB_ATTRIBUTES_HUD);
        event.registerAboveAll("player_other_attributes_hud", PlayerOtherAttributesHud.OTHER_PLAYER_HUD);
        event.registerAboveAll("item_exp_get_hud", ItemAndExpGetHud.ITEM_EXP_GET_HUD);
        event.registerAboveAll("attack_hint_hud", AttackHintHud.ATTACK_HINT_HUD);

        event.registerAboveAll("main_quest_hud", MainQuestHud.MAIN_QUEST_HUD);
        event.registerAboveAll("waypoint_hud", WaypointHud.WAYPOINT_HUD);
        event.registerAboveAll("mob_kill_entrustment_hud", MobKillEntrustmentHud.ENTRUSTMENT_HUD);
        event.registerAboveAll("new_team_instance_hud", NewTeamInstanceHud.NEW_TEAM_INSTANCE_HUD);

        event.registerAboveAll("quick_use_hud", QuickUseHud.QUICK_USE_HUD);
        event.registerAboveAll("skill_v2_hud", SkillV2Hud.SKILL_V2_HUD);
    }

    // 移除 AsteorBar 后，原版护甲条/坐骑血量条恢复显示：
    // 之前取消这两个 overlay 是为了避免与 AsteorBar 自绘的护甲/坐骑条重复。

    @SubscribeEvent
    public static void tooltipComps(RegisterClientTooltipComponentFactoriesEvent e) {
        e.register(TraditionalTooltip.MyTooltip.class, TraditionalTooltip::new);
        e.register(NewTooltip.MyNewTooltip.class, NewTooltip::new);
        e.register(AttributeTooltip.Line.class, AttributeTooltip::new);
    }
}
