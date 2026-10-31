package fun.wraq.commands.stable.ops;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import fun.wraq.common.fast.Te;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.forgespi.language.IModInfo;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.LinkedHashSet;
import java.util.Set;

/**
 * AI-Generated, 2026-10-31
 * /vmd summonmod <modid|all>
 * 将指定模组及其依赖模组的全部生物召唤到执行者当前位置；all 召唤所有模组的生物。
 */
public final class SummonModMobsCommand {

    private static final SimpleCommandExceptionType ERROR_MOD_NOT_FOUND =
            new SimpleCommandExceptionType(Component.literal("未找到该模组。"));

    private SummonModMobsCommand() {
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("vmd")
                .then(Commands.literal("summonmod")
                        .requires(source -> source.hasPermission(2))
                        .then(Commands.argument("mod", StringArgumentType.word())
                                .suggests((context, builder) -> {
                                    builder.suggest("all");
                                    ModList.get().getMods().forEach(info -> builder.suggest(info.getModId()));
                                    return builder.buildFuture();
                                })
                                .executes(context -> execute(context.getSource(),
                                        StringArgumentType.getString(context, "mod"))))));
    }

    @SuppressWarnings("deprecation")
    private static int execute(CommandSourceStack source, String modArgument) throws CommandSyntaxException {
        boolean all = "all".equalsIgnoreCase(modArgument);
        Set<String> mods = null;
        if (!all) {
            if (ModList.get().getModContainerById(modArgument).isEmpty()) {
                throw ERROR_MOD_NOT_FOUND.create();
            }
            mods = collectRelatedMods(modArgument);
        }

        ServerLevel level = source.getLevel();
        Vec3 origin = source.getPosition();
        Set<String> allowedMods = mods;
        int[] stats = new int[2];

        for (EntityType<?> type : ForgeRegistries.ENTITY_TYPES) {
            ResourceLocation id = ForgeRegistries.ENTITY_TYPES.getKey(type);
            if (id == null || (!all && !allowedMods.contains(id.getNamespace()))) {
                continue;
            }
            try {
                Entity entity = type.create(level);
                if (!(entity instanceof Mob mob)) {
                    continue;
                }
                int index = stats[0];
                double angle = index * 2.399963229728653;
                double radius = index == 0 ? 0 : 1.2 + (index % 5) * 0.55;
                mob.moveTo(origin.x + Math.cos(angle) * radius, origin.y,
                        origin.z + Math.sin(angle) * radius,
                        level.random.nextFloat() * 360.0F, 0.0F);
                mob.finalizeSpawn(level, level.getCurrentDifficultyAt(mob.blockPosition()),
                        MobSpawnType.COMMAND, null, null);
                mob.setPersistenceRequired();
                if (level.addFreshEntity(mob)) {
                    stats[0]++;
                } else {
                    continue;
                }
                stats[1]++;
            } catch (Exception ignored) {
                // 单个生物创建失败不应中断其余生物的召唤。
            }
        }

        String scope = all ? "全部模组" : String.join(", ", mods);
        int spawned = stats[0];
        int types = stats[1];
        source.sendSuccess(() -> Te.s("已召唤 ", spawned, " 只生物（", types, " 种），范围: ", scope), true);
        return spawned;
    }

    /**
     * 收集目标模组及其相关模组：
     * 1. 目标模组的（递归）前置依赖；
     * 2. 依赖目标模组的（递归）附属模组。
     * <p>
     * minecraft / forge 等系统模组不作为依赖加入，避免指定任意模组时把原版生物一并召唤。
     */
    private static Set<String> collectRelatedMods(String targetModId) {
        Set<String> result = new LinkedHashSet<>();
        result.add(targetModId);

        Set<String> dependencies = new LinkedHashSet<>();
        dependencies.add(targetModId);
        collectDependencies(targetModId, dependencies);
        result.addAll(dependencies);

        Set<String> dependents = new LinkedHashSet<>();
        dependents.add(targetModId);
        boolean changed = true;
        while (changed) {
            changed = false;
            for (IModInfo info : ModList.get().getMods()) {
                if (dependents.contains(info.getModId())) {
                    continue;
                }
                boolean dependsOnTarget = info.getDependencies().stream()
                        .anyMatch(dependency -> dependents.contains(dependency.getModId()));
                if (dependsOnTarget) {
                    dependents.add(info.getModId());
                    changed = true;
                }
            }
        }
        result.addAll(dependents);
        return result;
    }

    private static void collectDependencies(String modId, Set<String> result) {
        ModList.get().getModContainerById(modId).ifPresent(container -> {
            for (IModInfo.ModVersion dependency : container.getModInfo().getDependencies()) {
                String dependencyId = dependency.getModId();
                if (isSystemMod(dependencyId) || !ModList.get().isLoaded(dependencyId)
                        || !result.add(dependencyId)) {
                    continue;
                }
                collectDependencies(dependencyId, result);
            }
        });
    }

    private static boolean isSystemMod(String modId) {
        return "minecraft".equals(modId) || "forge".equals(modId) || "fml".equals(modId)
                || "javafml".equals(modId);
    }
}
