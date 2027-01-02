package fun.wraq.render.gui.illustrate.mobinfo;

import com.mojang.blaze3d.systems.RenderSystem;
import fun.wraq.common.attribute.BasicAttributeDescription;
import fun.wraq.common.attribute.MobAttributes;
import fun.wraq.events.mob.instance.instances.moontain.MoontainBoss3Instance;
import fun.wraq.series.moontain.equip.weapon.MoontainUtils;
import fun.wraq.common.fast.Te;
import fun.wraq.common.util.AttributeIcons;
import fun.wraq.common.util.ClientUtils;
import fun.wraq.common.util.Utils;
import fun.wraq.common.util.items.ItemAndRate;
import fun.wraq.events.mob.MobSpawn;
import fun.wraq.events.mob.attribute.MobAttributeSync;
import fun.wraq.networking.ModNetworking;
import fun.wraq.events.mob.instance.NoTeamInstanceModule;
import fun.wraq.events.mob.jungle.JungleMobSpawn;
import fun.wraq.process.func.damage.Damage;
import fun.wraq.process.system.teamInstance.NewTeamInstanceHandler;
import fun.wraq.render.gui.illustrate.Illustrate;
import fun.wraq.render.toolTip.CustomStyle;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

@OnlyIn(Dist.CLIENT)
public class MobInfoGui extends Screen {
    private static final int DROP_PREVIEW_LIMIT = 5;
    private static final int DROP_START = -43;
    private static final int DROP_STEP = 19;
    private static final int MORE_OFFSET = DROP_START + DROP_PREVIEW_LIMIT * DROP_STEP;
    private static final int ATTRIBUTE_OFFSET = 87;
    private static final int MECHANIC_OFFSET = 124;

    ResourceLocation GUI_TEXTURE = new ResourceLocation(Utils.MOD_ID, "textures/gui/tower.png");
    private final boolean showPauseMenu;
    private EditBox nameSearchBox;
    public static final Minecraft mc = Minecraft.getInstance();
    private static final Font fontRenderer = mc.font;
    private int page = 0;
    private MobAttributeSync.Snapshot snapshot;

    public void updateAttributes(MobAttributeSync.Snapshot snapshot) {
        this.snapshot = snapshot;
    }

    private List<MobInfo> displayedMobInfo = List.of();

    public MobInfoGui() {
        this(0);
    }

    public MobInfoGui(int page) {
        super(Component.translatable("menu.mob_info"));
        this.showPauseMenu = true;
        this.page = Math.max(0, page);
    }

    protected void init() {
        if (this.showPauseMenu) {
            String search = nameSearchBox == null ? "" : nameSearchBox.getValue();
            this.createMenu();
            this.nameSearchBox = new EditBox(this.font, this.width / 2 - 120, this.height / 2 - 124, 200, 20,
                    Component.translatable("mob_info.search"));
            this.nameSearchBox.setValue(search);
            this.addWidget(this.nameSearchBox);
            ModNetworking.sendToServer(MobAttributeSync.Request.query());
        }
    }

    private void createMenu() {
        int X = this.width / 2;
        int Y = this.height / 2;
        this.addRenderableWidget(Button.builder(Component.translatable("←"), (p_280814_) -> {
            if (page > 0) page --;
        }).pos(X - 39 + 5, Y - 20 + 97).size(20, 20).build());
        this.addRenderableWidget(Button.builder(Component.translatable("→"), (p_280814_) -> {
            if (page < maxPage()) page ++;
        }).pos(X + 20 + 5, Y - 20 + 97).size(20, 20).build());
        this.addRenderableWidget(Button.builder(Component.translatable("x"), (p_280814_) -> {
            this.minecraft.setScreen((Screen) null);
            this.minecraft.mouseHandler.grabMouse();
        }).pos(X + 136, Y - 98).size(12, 12).build());
        this.addRenderableWidget(Button.builder(Component.literal("返回图鉴"), (p_280814_) -> {
            this.minecraft.setScreen(new Illustrate(true, 0));
        }).pos(X + 150 - 60, Y - 98 - 20).size(28 * 2, 16).build());
    }

    public void render(GuiGraphics p_96310_, int x, int y, float v) {
        GuiGraphics guiGraphics = p_96310_;
        this.renderBackground(guiGraphics);
        RenderSystem.setShader(GameRenderer::getPositionTexShader);
        RenderSystem.setShaderColor(1, 1, 1, 1);
        RenderSystem.setShaderTexture(0, GUI_TEXTURE);
        int textureWidth = 300;
        int textureHeight = 200;
        guiGraphics.blit(GUI_TEXTURE, this.width / 2 - 150, this.height / 2 - 100,
                0, 0, 300, 200, textureWidth, textureHeight);
        String searchValue = this.nameSearchBox.getValue();
        List<MobInfo> mobInfoList = new ArrayList<>(getMobInfoList());
        if (!searchValue.isEmpty()) {
            List<MobInfo> newMobInfoList = mobInfoList.stream().filter(mobInfo -> {
                boolean nameContain = mobInfo.name.getString().contains(searchValue);
                boolean dropContain = mobInfo.dropList.stream().anyMatch(itemAndRate -> {
                    return Component.translatable("item.vmd." + itemAndRate.getItemStack().getItem())
                            .getString().contains(searchValue);
                });
                return nameContain || dropContain;
            }).toList();
            mobInfoList.clear();
            mobInfoList.addAll(newMobInfoList);
        }
        mobInfoList.sort(Comparator.comparingInt((MobInfo mobInfo) -> mobInfo.mobLevel)
                .thenComparing(mobInfo -> mobInfo.name.getString()));
        this.displayedMobInfo = mobInfoList;
        page = Math.min(page, maxPage());
        for (int i = 0 ; i < 5 ; i ++) {
            if (page * 5 + i < mobInfoList.size()) {
                MobInfo mobInfo = mobInfoList.get(page * 5 + i);
                int rowY = this.height / 2 - 73 + 32 * i;
                float nameScale = Math.min(1f, 92f / Math.max(1, font.width(mobInfo.name)));
                guiGraphics.pose().pushPose();
                guiGraphics.pose().translate(this.width / 2 - 100, rowY + 4, 0);
                guiGraphics.pose().scale(nameScale, nameScale, 1);
                guiGraphics.drawCenteredString(font, mobInfo.name, 0, -4, 0);
                guiGraphics.pose().popPose();
                renderDropPreview(guiGraphics, mobInfo, this.width / 2, this.height / 2 - 73 + 32 * i, x, y);
                if (mobInfo.introduction != null && !mobInfo.introduction.isEmpty()) {
                    String title = mobInfo.team ? "副本流程" : "特殊机制";
                    ChatFormatting color = mobInfo.team ? ChatFormatting.AQUA : ChatFormatting.RED;
                    Component label = Te.s("「" + title + "」", color);
                    int labelX = this.width / 2 + MECHANIC_OFFSET;
                    guiGraphics.drawCenteredString(font, label, labelX, rowY, 0);
                    if (Math.abs(x - labelX) <= font.width(label) / 2 && y >= rowY - 2 && y <= rowY + 9) {
                        List<Component> description = new ArrayList<>();
                        description.add(Te.s(title, color));
                        description.addAll(mobInfo.introduction);
                        guiGraphics.renderComponentTooltip(fontRenderer, description, x, y);
                    }
                }
                if (mobInfo.attributes != null) {
                    boolean editable = snapshot != null && snapshot.admin() && !mobInfo.targets.isEmpty();
                    int ax = width / 2 + ATTRIBUTE_OFFSET;
                    int ay = rowY - (mobInfo.targets.size() > 1 || editable ? 5 : 0);
                    int targetIndex = hitTarget(mobInfo, x, y, rowY);
                    if (mobInfo.targets.size() > 1) {
                        for (int j = 0; j < mobInfo.targets.size(); j++) {
                            String label = mobInfo.targets.get(j).label.getString();
                            guiGraphics.drawCenteredString(font, "「" + label.substring(label.lastIndexOf(' ') + 1) + "」",
                                    ax, ay + 12 * j, editable ? 0xFFFFCC55 : 0xFF55FF55);
                        }
                    } else {
                        guiGraphics.drawCenteredString(font, "「属性」", ax, ay, 0xFF55FF55);
                        if (editable) guiGraphics.drawCenteredString(font, "编辑", ax, ay + 12, 0xFFFFCC55);
                    }
                    if (targetIndex >= 0) {
                        List<Component> description = new ArrayList<>();
                        description.add(Te.s(mobInfo.name));
                        MobAttributes attributes = mobInfo.attributes;
                        if (!mobInfo.targets.isEmpty() && snapshot != null) {
                            Target target = mobInfo.targets.get(targetIndex);
                            if (mobInfo.targets.size() > 1) description.add(target.label);
                            attributes = snapshot.get(target.boss, target.id).applyTo(attributes);
                            if (editable) description.add(Te.s("左键编辑属性", ChatFormatting.GOLD));
                        }
                        addAttributeRows(description, attributes);
                        description.add(Te.s(" - 对其物理伤害倍率 ",
                                String.format("%.1f%%", Damage.defenceDamageDecreaseRate(attributes.defence,
                                        ClientUtils.BreakDefenceC, ClientUtils.BreakDefence0C) * 100),
                                CustomStyle.styleOfVolcano));
                        description.add(Te.s(" - 对其魔法伤害倍率 ",
                                String.format("%.1f%%", Damage.defenceDamageDecreaseRate(attributes.defence,
                                        ClientUtils.BreakManaDefenceC, ClientUtils.BreakManaDefence0C) * 100),
                                CustomStyle.styleOfMana));
                        description.add(Te.s(" - 受到其物理伤害倍率 ",
                                String.format("%.1f%%", Damage.defenceDamageDecreaseRate(ClientUtils.DefenceC,
                                        attributes.defencePenetration, attributes.defencePenetration0) * 100),
                                CustomStyle.styleOfVolcano));
                        description.add(Te.s(" - 若想更精确比对穿透数值，可以将主武器放在物品栏第一位"));
                        description.add(Te.s(" - 打开身份卡时会自动将当前选定物品切换至物品栏第一格"));
                        guiGraphics.renderComponentTooltip(fontRenderer, description, x, y);
                    }
                }
            }
        }

        guiGraphics.drawString(fontRenderer, Te.s("?查看帮助", ChatFormatting.WHITE),
                this.width / 2 - 146, this.height / 2 - 95, 0);

        if (x > this.width / 2 - 146 - 8 && x < this.width / 2 - 146 + 36
                && y > this.height / 2 - 96 && y < this.height / 2 - 96 + 8) {
            List<Component> components = List.of(
                    Te.s("1.在搜索栏中，输入", "材料名称", CustomStyle.styleOfLife,
                            " / ", "怪物名称", ChatFormatting.RED, "即可找到对应怪物及其掉落信息"),
                    Te.s("2.条目会按照自身等级与怪物的差值进行排序，等级差值越小排序越前")
            );
            guiGraphics.renderComponentTooltip(fontRenderer, components, x, y);
        }

        guiGraphics.drawCenteredString(fontRenderer, Component.literal("" + (page + 1))
                .withStyle(ChatFormatting.WHITE), this.width / 2 + 5, this.height / 2 - 22 + 105, 0);
        this.nameSearchBox.render(guiGraphics, x, y, v);
        super.render(p_96310_, x, y, v);
    }

    private record AttributeRow(Component left, Component right) {
    }

    private static void addAttributeRows(List<Component> description, MobAttributes attributes) {
        List<AttributeRow> rows = List.of(
                new AttributeRow(
                        attribute(AttributeIcons.MAXHEALTH, "最大生命", String.format("%.0f", attributes.maxHealth)),
                        attribute(AttributeIcons.ATTACK, "基础攻击", String.format("%.0f", attributes.attackDamage))),
                new AttributeRow(
                        attribute(AttributeIcons.DEFENCE, "基础护甲", String.format("%.0f", attributes.defence)),
                        attribute(AttributeIcons.MANADEFENCE, "基础魔抗", String.format("%.0f", attributes.manaDefence))),
                new AttributeRow(
                        attribute(AttributeIcons.CRITRATE, "暴击几率", String.format("%.0f%%", attributes.critRate * 100)),
                        attribute(AttributeIcons.CRITDAMAGE, "暴击伤害", String.format("%.0f%%", attributes.critDamage * 100))),
                new AttributeRow(
                        attribute(AttributeIcons.BREAKDEFENCE, "百分比穿透", String.format("%.0f%%", attributes.defencePenetration * 100)),
                        attribute(AttributeIcons.BREAKDEFENCE, "固定穿透", String.format("%.0f", attributes.defencePenetration0))),
                new AttributeRow(
                        attribute(AttributeIcons.HEALSTEAL, "生命偷取", String.format("%.0f%%", attributes.healthSteal * 100)),
                        attribute(AttributeIcons.SPEED, "移动速度", BasicAttributeDescription.getDecimal(attributes.movementSpeed, 4))),
                new AttributeRow(
                        attribute(AttributeIcons.HEALTHRECOVER, "生命回复", String.format("%.1f%%/秒", attributes.percentHealthRecover * 100)),
                        attributes.healthRecover > 0
                                ? attribute(AttributeIcons.HEALTHRECOVER, "固定回复", String.format("%.1f/秒", attributes.healthRecover))
                                : Component.empty()));
        int spaceWidth = fontRenderer.width(" ");
        int widestLeft = rows.stream().mapToInt(row -> fontRenderer.width(row.left())).max().orElse(0);
        int columnStart = widestLeft + 12;
        for (AttributeRow row : rows) {
            int padding = (columnStart - fontRenderer.width(row.left()) + spaceWidth - 1) / spaceWidth;
            description.add(Component.empty().append(row.left()).append(" ".repeat(padding)).append(row.right()));
        }
    }

    private static Component attribute(String icon, String label, String value) {
        return AttributeIcons.line(icon, " ", Component.literal(label).withStyle(ChatFormatting.GRAY), " ", value);
    }

    private void renderDropPreview(GuiGraphics graphics, MobInfo mobInfo, int centerX, int rowY, int mouseX, int mouseY) {
        List<ItemAndRate> drops = sortedDrops(mobInfo);
        int shown = Math.min(DROP_PREVIEW_LIMIT, drops.size());
        int startX = centerX + DROP_START;
        for (int i = 0; i < shown; i++) {
            ItemAndRate drop = drops.get(i);
            int itemX = startX + i * DROP_STEP;
            graphics.renderItem(drop.getItemStack(), itemX, rowY - 4);
            graphics.renderItemDecorations(fontRenderer, drop.getItemStack(), itemX, rowY - 4);
            ChatFormatting color = rateColor(drop.getRate());
            graphics.pose().pushPose();
            graphics.pose().translate(itemX + 8, rowY + 12, 0);
            String rate = formatRate(drop.getRate());
            float scale = Math.min(0.75f, (DROP_STEP - 2f) / fontRenderer.width(rate));
            graphics.pose().scale(scale, scale, 1);
            graphics.drawCenteredString(fontRenderer, rate, 0, 0,
                    color.getColor() == null ? 0xFFFFFFFF : color.getColor());
            graphics.pose().popPose();
            if (mouseX >= itemX && mouseX < itemX + 16 && mouseY >= rowY - 4 && mouseY < rowY + 12) {
                graphics.renderTooltip(fontRenderer, drop.getItemStack(), mouseX, mouseY);
            }
        }
        if (drops.size() > shown) {
            int moreX = centerX + MORE_OFFSET;
            graphics.drawString(fontRenderer, "[...]", moreX, rowY - 4, 0xFFFFFFFF);
            if (mouseX >= moreX && mouseX < moreX + fontRenderer.width("[...]")
                    && mouseY >= rowY - 4 && mouseY < rowY + 12) {
                graphics.renderComponentTooltip(fontRenderer, List.of(
                        Te.s("剩余" + (drops.size() - shown) + "个物品", ChatFormatting.GRAY),
                        Te.s("点击查看详情", ChatFormatting.AQUA)
                ), mouseX, mouseY);
            }
        }
    }

    private static List<ItemAndRate> sortedDrops(MobInfo mobInfo) {
        if (!mobInfo.groups.isEmpty()) return mobInfo.dropList;
        return mobInfo.dropList.stream()
                .filter(drop -> !drop.getItemStack().isEmpty())
                .sorted(Comparator.comparingDouble(ItemAndRate::getRate))
                .toList();
    }

    static String formatRate(double rate) {
        if (rate > 1) return "×" + BasicAttributeDescription.getDecimal(rate, 3);
        return BasicAttributeDescription.getDecimal(rate * 100, 3) + "%";
    }

    private static ChatFormatting rateColor(double rate) {
        double percent = rate * 100;
        if (percent < 1) {
            return ChatFormatting.RED;
        }
        if (percent < 5) {
            return ChatFormatting.GOLD;
        }
        if (percent < 10) {
            return ChatFormatting.AQUA;
        }
        return ChatFormatting.WHITE;
    }

    private int hitTarget(MobInfo info, double x, double y, int rowY) {
        if (Math.abs(x - width / 2 - ATTRIBUTE_OFFSET) > 16 || info.attributes == null) return -1;
        boolean split = info.targets.size() > 1;
        boolean twoLines = split || (snapshot != null && snapshot.admin() && !info.targets.isEmpty());
        double dy = y - rowY;
        if (dy < (twoLines ? -7 : -3) || dy >= (twoLines ? 17 : 10)) return -1;
        return split && dy >= 5 ? 1 : 0;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (super.mouseClicked(mouseX, mouseY, button)) {
            return true;
        }
        for (int i = 0; i < 5; i++) {
            MobInfo mobInfo = getDisplayMobInfo(i);
            if (mobInfo == null) {
                continue;
            }
            int target = hitTarget(mobInfo, mouseX, mouseY, height / 2 - 73 + i * 32);
            if (button == 0 && target >= 0 && snapshot != null && snapshot.admin() && !mobInfo.targets.isEmpty()) {
                minecraft.setScreen(new MobAttributeEditor(this, mobInfo.targets.get(target), mobInfo.attributes, snapshot));
                return true;
            }
            List<ItemAndRate> drops = sortedDrops(mobInfo);
            if (drops.size() > DROP_PREVIEW_LIMIT) {
                int rowY = this.height / 2 - 73 + 32 * i;
                int moreX = this.width / 2 + MORE_OFFSET;
                if (mouseX >= moreX && mouseX < moreX + fontRenderer.width("[...]")
                        && mouseY >= rowY - 4 && mouseY < rowY + 12) {
                    this.minecraft.setScreen(new MobDropDetailScreen(mobInfo, page));
                    return true;
                }
            }
        }
        return false;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        if (displayedMobInfo.isEmpty()) {
            return false;
        }
        int direction = delta > 0 ? -1 : 1;
        int nextPage = Math.max(0, Math.min(page + direction, maxPage()));
        if (nextPage == page) {
            return false;
        }
        page = nextPage;
        return true;
    }

    private int maxPage() {
        return Math.max(0, (displayedMobInfo.size() - 1) / 5);
    }

    private MobInfo getDisplayMobInfo(int index) {
        int target = page * 5 + index;
        return target < displayedMobInfo.size() ? displayedMobInfo.get(target) : null;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    public record Target(boolean boss, String id, Component label) {}

    record DropGroup(String label, List<ItemAndRate> items) {}

    private static DropGroup pool(String label, List<net.minecraft.world.item.Item> items, double chance) {
        return new DropGroup(label + "  " + formatRate(chance), items.stream()
                .map(item -> new ItemAndRate(item, chance / items.size())).toList());
    }

    public record MobInfo(Component name, int mobLevel, List<ItemAndRate> dropList,
                          List<Component> introduction, MobAttributes attributes, boolean team, List<Target> targets,
                          List<DropGroup> groups) {
        public MobInfo(Component name, int mobLevel, List<ItemAndRate> dropList, List<Component> introduction,
                       MobAttributes attributes, boolean team, List<Target> targets) {
            this(name, mobLevel, dropList, introduction, attributes, team, targets, List.of());
        }
    }

    public static List<MobInfo> mobInfoList = new ArrayList<>();

    public List<MobInfo> getMobInfoList() {
        if (mobInfoList.isEmpty()) {
            NoTeamInstanceModule.getAllInstance().forEach(noTeamInstance -> {
                List<ItemAndRate> drops = noTeamInstance.getRewardList();
                List<DropGroup> groups = List.of();
                // 额外奖励由 exReward 独立结算，仅在图鉴展开各池，避免重复发奖。
                if (noTeamInstance instanceof MoontainBoss3Instance) {
                    drops = drops.stream().filter(drop -> !drop.getItemStack().isEmpty()).toList();
                    double half = MoontainBoss3Instance.EQUIP_CHANCE / 2;
                    groups = List.of(new DropGroup("常规掉落", drops),
                            pool("武器", MoontainUtils.getMoontainWeapons(), half),
                            pool("防具", MoontainUtils.getMoontainArmors(), half),
                            pool("饰品", MoontainUtils.getMoontainCurios(), MoontainBoss3Instance.CURIO_CHANCE));
                    drops = groups.stream().flatMap(group -> group.items().stream()).toList();
                }
                mobInfoList.add(new MobInfo(Te.s("领主级 - ", ChatFormatting.RED,
                        Utils.getLevelDescription(noTeamInstance.level), " ", noTeamInstance.name),
                        noTeamInstance.level,
                        drops,
                        noTeamInstance.getIntroduction(),
                        noTeamInstance.getMainMobAttributes(), false,
                        noTeamInstance.getAttributeProfiles().entrySet().stream()
                                .sorted(java.util.Map.Entry.comparingByKey())
                                .map(e -> new Target(true, noTeamInstance.getProfileId(e.getKey()), e.getValue()))
                                .toList(), groups));
            });
            MobSpawn.getAllControllers(false).forEach(mobSpawnController -> {
                List<ItemAndRate> drops = mobSpawnController.getDropList();
                if (drops.isEmpty()) {
                    drops = mobSpawnController.getDropList(mobSpawnController.averageLevel);
                }
                mobInfoList.add(new MobInfo(Te.s(Utils.getLevelDescription(mobSpawnController.averageLevel),
                        " ", mobSpawnController.mobName),
                        mobSpawnController.averageLevel,
                        drops,
                        List.of(),
                        mobSpawnController.getMobAttributes(), false,
                        List.of(new Target(false, mobSpawnController.getAttributeId(), mobSpawnController.mobName))));
            });
            NewTeamInstanceHandler.getInstances().forEach(newTeamInstance -> {
                mobInfoList.add(new MobInfo(Te.s(Utils.getLevelDescription(newTeamInstance.levelRequire),
                        " 组队副本 ", ChatFormatting.AQUA, newTeamInstance.description),
                        newTeamInstance.levelRequire,
                        newTeamInstance.getRewardList(),
                        newTeamInstance.guideTooltip(),
                        newTeamInstance.getMainMobAttributes(), true, List.of()));
            });
            JungleMobSpawn.getOverworldController().forEach(controller -> {
                mobInfoList.add(new MobInfo(Te.s(Utils.getLevelDescription(controller.mobXpLevel),
                        " ", controller.name),
                        controller.mobXpLevel,
                        controller.getRewardItemList(),
                        controller.getSpecialDescription(),
                        controller.getMobAttributes(), false, List.of()));
            });
        }
        return mobInfoList;
    }
}
