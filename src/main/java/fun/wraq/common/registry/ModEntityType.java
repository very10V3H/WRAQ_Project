package fun.wraq.common.registry;

import fun.wraq.common.util.Utils;
import fun.wraq.entities.entities.Boss2.Boss2;
import fun.wraq.entities.entities.Civil.Civil;
import fun.wraq.entities.entities.GraySlime.GraySlime;
import fun.wraq.entities.entities.MainBoss.MainBoss;
import fun.wraq.entities.entities.SakuraMob.SakuraMob;
import fun.wraq.entities.entities.SaplingSprite.SaplingSprite;
import fun.wraq.entities.entities.Scarecrow.Scarecrow;
import fun.wraq.entities.entities.SoraSword.SoraSwordAir;
import fun.wraq.entities.entities.npc.VmdStandingNpc;
import fun.wraq.projectiles.firework.Firework;
import fun.wraq.projectiles.mana.*;
import fun.wraq.projectiles.mana.swordair.SwordAir;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModEntityType {
    public static final DeferredRegister<EntityType<?>> ENTITY_TYPES =
            DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, Utils.MOD_ID);

    public static final RegistryObject<EntityType<MainBoss>> HETITY = ENTITY_TYPES.register("hboss",
            () -> EntityType.Builder.of(MainBoss::new, MobCategory.MONSTER).sized(3F, 3F).setTrackingRange(30)
                    .build(new ResourceLocation(Utils.MOD_ID, "hboss").toString()));

    public static final RegistryObject<EntityType<SakuraMob>> SakuraMob =
            ENTITY_TYPES.register("sakuramob",
                    () -> EntityType.Builder.of(SakuraMob::new, MobCategory.CREATURE)
                            .sized(0.75f, 1)
                            .build(new ResourceLocation(Utils.MOD_ID, "sakuramob").toString()));
    public static final RegistryObject<EntityType<Scarecrow>> Scarecrow =
            ENTITY_TYPES.register("scarecrow",
                    () -> EntityType.Builder.of(Scarecrow::new, MobCategory.CREATURE)
                            .sized(1, 2)
                            .build(new ResourceLocation(Utils.MOD_ID, "scarecrow").toString()));

    /**
     * AI-Generated, 2026-10-27
     * 树苗精灵：直接用原版树苗方块模型渲染的被动生物。
     */
    public static final RegistryObject<EntityType<SaplingSprite>> SAPLING_SPRITE =
            ENTITY_TYPES.register("sapling_sprite",
                    () -> EntityType.Builder.of(SaplingSprite::new, MobCategory.CREATURE)
                            .sized(0.8f, 0.9f)
                            .clientTrackingRange(10)
                            .build(new ResourceLocation(Utils.MOD_ID, "sapling_sprite").toString()));

    public static final RegistryObject<EntityType<ManaArrow>> NEW_ARROW_PLAIN =
            ENTITY_TYPES.register("new_arrow_plain",
                    () -> EntityType.Builder.<ManaArrow>of(ManaArrow::new, MobCategory.MISC)
                            .sized(0.5f, 0.5f)
                            .build(new ResourceLocation(Utils.MOD_ID, "new_arrow_plain").toString()));
    public static final RegistryObject<EntityType<ManaArrow>> NEW_ARROW =
            ENTITY_TYPES.register("new_arrow",
                    () -> EntityType.Builder.<ManaArrow>of(ManaArrow::new, MobCategory.MISC)
                            .sized(0.5f, 0.5f)
                            .build(new ResourceLocation(Utils.MOD_ID, "new_arrow").toString()));
    public static final RegistryObject<EntityType<ManaArrow>> NEW_ARROW_MAGMA =
            ENTITY_TYPES.register("new_arrow_magma",
                    () -> EntityType.Builder.<ManaArrow>of(ManaArrow::new, MobCategory.MISC)
                            .sized(0.5f, 0.5f)
                            .build(new ResourceLocation(Utils.MOD_ID, "new_arrow_magma").toString()));
    public static final RegistryObject<EntityType<ManaArrow>> NEW_ARROW_WORLD =
            ENTITY_TYPES.register("new_arrow_world",
                    () -> EntityType.Builder.<ManaArrow>of(ManaArrow::new, MobCategory.MISC)
                            .sized(0.5f, 0.5f)
                            .build(new ResourceLocation(Utils.MOD_ID, "new_arrow_world").toString()));
    public static final RegistryObject<EntityType<ManaArrow>> NEW_ARROW_NETHER =
            ENTITY_TYPES.register("new_arrow_nether",
                    () -> EntityType.Builder.<ManaArrow>of(ManaArrow::new, MobCategory.MISC)
                            .sized(0.5f, 0.5f)
                            .build(new ResourceLocation(Utils.MOD_ID, "new_arrow_nether").toString()));
    public static final RegistryObject<EntityType<Firework>> FIRE_WORK =
            ENTITY_TYPES.register("fire_work",
                    () -> EntityType.Builder.<Firework>of(Firework::new, MobCategory.MISC)
                            .sized(0.5f, 0.5f)
                            .build(new ResourceLocation(Utils.MOD_ID, "fire_work").toString()));
    public static final RegistryObject<EntityType<ManaArrow>> NEW_ARROW_SEA =
            ENTITY_TYPES.register("new_arrow_sea",
                    () -> EntityType.Builder.<ManaArrow>of(ManaArrow::new, MobCategory.MISC)
                            .sized(0.5f, 0.5f)
                            .build(new ResourceLocation(Utils.MOD_ID, "new_arrow_sea").toString()));

    public static final RegistryObject<EntityType<ManaArrow>> NEW_ARROW_SAKURA =
            ENTITY_TYPES.register("new_arrow_sakura",
                    () -> EntityType.Builder.<ManaArrow>of(ManaArrow::new, MobCategory.MISC)
                            .sized(0.5f, 0.5f)
                            .build(new ResourceLocation(Utils.MOD_ID, "new_arrow_sakura").toString()));

    public static final RegistryObject<EntityType<ManaArrow>> NEW_ARROW_SNOW =
            ENTITY_TYPES.register("new_arrow_snow",
                    () -> EntityType.Builder.<ManaArrow>of(ManaArrow::new, MobCategory.MISC)
                            .sized(0.5f, 0.5f)
                            .build(new ResourceLocation(Utils.MOD_ID, "new_arrow_snow").toString()));

    public static final RegistryObject<EntityType<Meteorite>> METEORITE =
            ENTITY_TYPES.register("meteorite",
                    () -> EntityType.Builder.<Meteorite>of(Meteorite::new, MobCategory.MISC)
                            .sized(0.75f, 0.75f)
                            .build(new ResourceLocation(Utils.MOD_ID, "meteorite").toString()));

    public static final RegistryObject<EntityType<Boss2>> Boss2 =
            ENTITY_TYPES.register("boss2",
                    () -> EntityType.Builder.of(Boss2::new, MobCategory.MONSTER)
                            .sized(0.75f, 2)
                            .build(new ResourceLocation(Utils.MOD_ID, "boss2").toString()));

    public static final RegistryObject<EntityType<SwordAir>> SWORD_AIR =
            ENTITY_TYPES.register("sword_air",
                    () -> EntityType.Builder.<SwordAir>of(SwordAir::new, MobCategory.MISC)
                            .sized(0.25f, 0.25f)
                            .build(new ResourceLocation(Utils.MOD_ID, "sword_air").toString()));

    public static final RegistryObject<EntityType<SoraSwordAir>> SORA_SWORD_AIR =
            ENTITY_TYPES.register("sora_sword_air",
                    () -> EntityType.Builder.<SoraSwordAir>of(SoraSwordAir::new, MobCategory.MISC)
                            .sized(0.25f, 0.25f)
                            .build(new ResourceLocation(Utils.MOD_ID, "sora_sword_air").toString()));

    public static final RegistryObject<EntityType<SoraSwordAir>> SORA_RED_SWORD_AIR =
            ENTITY_TYPES.register("sora_red_sword_air",
                    () -> EntityType.Builder.<SoraSwordAir>of(SoraSwordAir::new, MobCategory.MISC)
                            .sized(0.25f, 0.25f)
                            .build(new ResourceLocation(Utils.MOD_ID, "sora_red_sword_air").toString()));

    public static final RegistryObject<EntityType<BlazeSword>> BLAZE_SWORD =
            ENTITY_TYPES.register("blaze_sword",
                    () -> EntityType.Builder.<BlazeSword>of(BlazeSword::new, MobCategory.MISC)
                            .sized(0.75f, 0.75f)
                            .build(new ResourceLocation(Utils.MOD_ID, "blaze_sword").toString()));

    public static final RegistryObject<EntityType<Civil>> CIVIL =
            ENTITY_TYPES.register("civil",
                    () -> EntityType.Builder.<Civil>of(Civil::new, MobCategory.MISC)
                            .sized(0.75f, 1.83f)
                            .build(new ResourceLocation(Utils.MOD_ID, "civil").toString()));

    public static final RegistryObject<EntityType<GraySlime>> GRAY_SLIME =
            ENTITY_TYPES.register("gray_slime",
                    () -> EntityType.Builder.of(GraySlime::new, MobCategory.MONSTER)
                            .sized(2.04F, 2.04F)
                            .clientTrackingRange(10)
                            .build(new ResourceLocation(Utils.MOD_ID, "gray_slime").toString()));

    /**
     * AI-Generated, 2026-10-17
     * 玩家模型 NPC（替代 CustomNPCs）。MobCategory 用 MISC：不参与刷怪上限，
     * 但仍按 clientTrackingRange 同步给附近玩家。
     */
    public static final RegistryObject<EntityType<VmdStandingNpc>> VMD_STANDING_NPC =
            ENTITY_TYPES.register("npc",
                    () -> EntityType.Builder.<VmdStandingNpc>of(VmdStandingNpc::new, MobCategory.MISC)
                            .sized(0.6F, 1.8F)
                            .clientTrackingRange(10)
                            .build(new ResourceLocation(Utils.MOD_ID, "npc").toString()));
}
