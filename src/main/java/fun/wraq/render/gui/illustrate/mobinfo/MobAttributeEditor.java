package fun.wraq.render.gui.illustrate.mobinfo;

import fun.wraq.common.attribute.MobAttributes;
import fun.wraq.events.mob.attribute.MobAttributeOverride;
import fun.wraq.events.mob.attribute.MobAttributeSync;
import fun.wraq.networking.ModNetworking;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.math.BigDecimal;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

public final class MobAttributeEditor extends Screen {
    private record Field(String key, String label, boolean percent) {
        String format(double value) {
            return BigDecimal.valueOf(value).movePointRight(percent ? 2 : 0).stripTrailingZeros().toPlainString();
        }

        double parse(String input) {
            if (!input.matches("[0-9]*\\.?[0-9]+")) throw new IllegalArgumentException();
            double value = new BigDecimal(input).movePointLeft(percent ? 2 : 0).doubleValue();
            if (MobAttributeOverride.validateValue(key, value) != value) throw new IllegalArgumentException();
            return value;
        }
    }

    private static final Field[] FIELDS = {
            new Field("maxHealth", "最大生命", false),
            new Field("attackDamage", "基础攻击", false),
            new Field("defence", "基础护甲", false),
            new Field("manaDefence", "基础魔抗", false),
            new Field("movementSpeed", "移动速度", false),
            new Field("healthRecover", "每秒回复", false),
            new Field("critRate", "暴击几率%", true),
            new Field("critDamage", "暴击伤害%", true),
            new Field("defencePenetration", "护甲穿透%", true),
            new Field("defencePenetration0", "固定穿透", false),
            new Field("healthSteal", "生命偷取%", true),
            new Field("percentHealthRecover", "每秒回复%", true)
    };

    private final MobInfoGui parent;
    private final MobInfoGui.Target target;
    private final MobAttributes base;
    private final Map<Field, EditBox> inputs = new LinkedHashMap<>();
    // An explicit override can equal the base value and still bypass spawn-point scaling.
    private final Set<Field> resets = new HashSet<>();
    private MobAttributeOverride original;
    private Button save;
    private String message = "";
    private boolean pending;
    private int waitTicks;

    public MobAttributeEditor(MobInfoGui parent, MobInfoGui.Target target, MobAttributes base,
                              MobAttributeSync.Snapshot snapshot) {
        super(Component.literal("怪物属性 · ").append(target.label()));
        this.parent = parent;
        this.target = target;
        this.base = base;
        original = snapshot.get(target.boss(), target.id());
    }

    @Override
    protected void init() {
        int left = width / 2 - 152, top = height / 2 - 110;
        for (int i = 0; i < FIELDS.length; i++) {
            Field field = FIELDS[i];
            int x = left + 6 + i / 6 * 150, y = top + 36 + i % 6 * 21;
            EditBox box = addRenderableWidget(new EditBox(font, x + 52, y, 69, 16, Component.literal(field.label)));
            box.setMaxLength(64);
            EditBox previous = inputs.put(field, box);
            box.setValue(previous == null ? initial(field) : previous.getValue());
            box.setResponder(value -> {
                resets.remove(field);
                message = "";
            });
            addRenderableWidget(Button.builder(Component.literal("↺"), b -> reset(field, box))
                    .pos(x + 124, y - 1).size(17, 18).build());
        }
        addRenderableWidget(Button.builder(Component.literal("返回图鉴"), b -> onClose())
                .pos(left + 8, top + 194).size(78, 19).build());
        addRenderableWidget(Button.builder(Component.literal("全部还原"), b ->
                inputs.forEach(this::reset))
                .pos(left + 112, top + 194).size(80, 19).build());
        save = addRenderableWidget(Button.builder(Component.literal("保存修改"), b -> submit())
                .pos(left + 218, top + 194).size(78, 19).build());
        setPending(pending);
    }

    private String initial(Field field) {
        Double value = original.get(field.key);
        return field.format(value == null ? MobAttributeOverride.getBaseValue(base, field.key) : value);
    }

    private void reset(Field field, EditBox box) {
        box.setValue(field.format(MobAttributeOverride.getBaseValue(base, field.key)));
        if (original.get(field.key) != null) resets.add(field);
    }

    private void setPending(boolean waiting) {
        pending = waiting;
        waitTicks = 0;
        inputs.values().forEach(box -> box.setEditable(!waiting));
        for (var child : children()) {
            if (child instanceof Button button) button.active = !waiting;
        }
    }

    private void submit() {
        if (pending) return;
        MobAttributeOverride updated = original;
        for (Field field : FIELDS) {
            String text = inputs.get(field).getValue().trim();
            if (resets.contains(field) || text.isEmpty()) {
                updated = updated.without(field.key);
                continue;
            }
            if (text.equals(initial(field))) continue;
            try {
                updated = updated.with(field.key, field.parse(text));
            } catch (IllegalArgumentException invalid) {
                setFocused(inputs.get(field));
                message = field.label + (field.key.equals("maxHealth") ? "必须至少为 1" : "请输入非负数");
                return;
            }
        }
        if (updated.equals(original)) {
            message = "没有需要保存的修改";
            return;
        }
        setPending(true);
        message = "正在保存…";
        ModNetworking.sendToServer(new MobAttributeSync.Request(target.boss(), target.id(), original, updated));
    }

    public void updateAttributes(MobAttributeSync.Snapshot snapshot) {
        parent.updateAttributes(snapshot);
        if (!snapshot.admin()) {
            onClose();
            return;
        }
        if (!pending || snapshot.message().isEmpty()) return;
        original = snapshot.get(target.boss(), target.id());
        resets.clear();
        inputs.forEach((field, box) -> box.setValue(initial(field)));
        message = snapshot.message();
        setPending(false);
    }

    @Override
    public void tick() {
        inputs.values().forEach(EditBox::tick);
        if (pending && ++waitTicks >= 100) {
            setPending(false);
            message = "未收到保存结果，请返回图鉴核对";
        }
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float tick) {
        renderBackground(g);
        int x = width / 2 - 152, y = height / 2 - 110;
        g.fill(x, y, x + 304, y + 220, 0xFF86E6FF);
        g.fillGradient(x + 2, y + 2, x + 302, y + 218, 0xFF385D90, 0xFF1D365E);
        g.drawCenteredString(font, title, width / 2, y + 6, 0xFFFFFFFF);
        g.drawCenteredString(font, target.id(), width / 2, y + 19, 0xFF9DDCFF);
        String hint = "灰色基础值，青色覆盖值，黄色待保存。百分比填 15 表示 15%";
        boolean changed = false;
        for (int i = 0; i < FIELDS.length; i++) {
            Field field = FIELDS[i];
            EditBox box = inputs.get(field);
            int left = x + 6 + i / 6 * 150, top = y + 36 + i % 6 * 21;
            boolean dirty = resets.contains(field) || !initial(field).equals(box.getValue());
            changed |= dirty;
            box.setTextColor(dirty ? 0xFFFFCC55 : original.get(field.key) == null ? 0xFFCCCCCC : 0xFF55FFFF);
            g.drawString(font, field.label, left, top + 4, dirty ? 0xFFFFCC55 : 0xFFFFFFFF);
            if (mouseX >= left && mouseX < left + 141 && mouseY >= top && mouseY < top + 16) {
                hint = field.key + "  基础值 " + field.format(MobAttributeOverride.getBaseValue(base, field.key))
                        + (field.percent ? "%" : "") + "  右侧按钮还原";
            }
        }
        save.active = changed && !pending;
        g.drawCenteredString(font, hint, width / 2, y + 164, 0xFFBDEFFF);
        g.drawCenteredString(font, message.isEmpty() ? "下次生成生效，服务器重启后还原" : message,
                width / 2, y + 179, 0xFFFFDE82);
        super.render(g, mouseX, mouseY, tick);
    }

    @Override public void onClose() { minecraft.setScreen(parent); }
    @Override public boolean isPauseScreen() { return false; }
}
