package fun.wraq.process.system.smelt;

import fun.wraq.networking.ModNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

import java.util.List;

@OnlyIn(Dist.CLIENT)
final class SmeltEquipmentScreen extends Screen {
    private record Choice(int slot, ItemStack stack) {}

    private final SmeltRecipeScreen parent;
    private final SmeltRecipe recipe;
    private final List<Choice> choices;
    private int index;
    private Button confirm;

    SmeltEquipmentScreen(SmeltRecipeScreen parent, SmeltRecipe recipe, List<Integer> slots) {
        super(Component.literal("确认消耗装备"));
        this.parent = parent;
        this.recipe = recipe;
        var inventory = Minecraft.getInstance().player.getInventory();
        choices = slots.stream().map(i -> new Choice(i, inventory.items.get(i).copy())).toList();
    }

    private boolean valid() {
        Choice choice = choices.get(index);
        return minecraft.player != null && recipe.eligible(minecraft.player, choice.slot, choice.stack.getItem())
                && ItemStack.matches(choice.stack, minecraft.player.getInventory().items.get(choice.slot));
    }

    @Override
    protected void init() {
        int x = width / 2, y = height / 2;
        if (choices.size() > 1) {
            addRenderableWidget(Button.builder(Component.literal("←"), b ->
                    index = Math.floorMod(index - 1, choices.size())).bounds(x - 59, y - 34, 20, 18).build());
            addRenderableWidget(Button.builder(Component.literal("→"), b ->
                    index = (index + 1) % choices.size()).bounds(x + 39, y - 34, 20, 18).build());
        }
        confirm = addRenderableWidget(Button.builder(Component.literal("确认消耗"), b -> {
            if (!valid()) return;
            Choice choice = choices.get(index);
            ModNetworking.sendToServer(new SmeltRequestC2SPacket(recipe.ordinal(), choice.slot, choice.stack));
            parent.resetChoice();
            onClose();
        }).bounds(x - 89, y + 42, 84, 18).build());
        addRenderableWidget(Button.builder(Component.literal("取消"), b -> onClose())
                .bounds(x + 5, y + 42, 84, 18).build());
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float partialTick) {
        renderBackground(g);
        int x = width / 2, y = height / 2;
        Choice choice = choices.get(index);
        confirm.active = valid();
        g.fill(x - 118, y - 72, x + 118, y + 70, 0xFF111111);
        g.fill(x - 117, y - 71, x + 117, y + 69, 0xFF444444);
        g.fill(x - 117, y - 71, x + 117, y - 50, 0xFF707070);
        g.drawCenteredString(font, title, x, y - 65, 0xFFFFFFFF);
        g.fill(x - 12, y - 37, x + 12, y - 13, 0xFF55FFFF);
        g.fill(x - 11, y - 36, x + 11, y - 14, 0xFF232323);
        g.renderItem(choice.stack, x - 8, y - 33);
        g.drawCenteredString(font, choice.stack.getHoverName(), x, y - 8, 0xFFFFFFFF);
        String slot = choice.slot < 9 ? "快捷栏 " + (choice.slot + 1) : "背包 " + (choice.slot - 8);
        g.drawCenteredString(font, slot + "    " + (index + 1) + " / " + choices.size() + "    悬停查看属性",
                x, y + 6, 0xFF55FFFF);
        g.drawCenteredString(font, confirm.active ? "炼造将消耗此装备及其强化、镶嵌" : "装备已变化，请重新选择",
                x, y + 23, 0xFFFF8888);
        super.render(g, mx, my, partialTick);
        if (Math.abs(mx - x) <= 12 && Math.abs(my - y + 25) <= 12) {
            g.renderTooltip(font, choice.stack.copy(), mx, my);
        }
    }

    @Override
    public void onClose() {
        minecraft.setScreen(parent);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
