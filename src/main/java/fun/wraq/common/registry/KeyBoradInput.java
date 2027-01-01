package fun.wraq.common.registry;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.settings.KeyConflictContext;
import net.minecraftforge.client.settings.KeyModifier;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;


@Mod.EventBusSubscriber(value = Dist.CLIENT)
public class KeyBoradInput {
    public static final String KEY_CATEGORY = "key.category.vmd.vmd";

    public static final KeyMapping SKILL_SCREEN = new KeyMapping("key.vmd.skill_screen", KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_N, KEY_CATEGORY);

    public static final KeyMapping MASTERY_SCREEN = new KeyMapping("key.vmd.mastery_screen", KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_COMMA, KEY_CATEGORY);

    public static final KeyMapping NEW_SKILL_1 = new KeyMapping("key.vmd.new_skill_1", KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_Q, KEY_CATEGORY);

    public static final KeyMapping NEW_SKILL_2 = new KeyMapping("key.vmd.new_skill_2", KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_C, KEY_CATEGORY);

    public static final KeyMapping NEW_SKILL_3 = new KeyMapping("key.vmd.new_skill_3", KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_V, KEY_CATEGORY);

    public static final KeyMapping NEW_SKILL_4 = new KeyMapping("key.vmd.new_skill_4", KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_G, KEY_CATEGORY);

    public static final KeyMapping USE5 = new KeyMapping("key.vmd.ues_5", KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_H, KEY_CATEGORY);

    public static final KeyMapping USE6 = new KeyMapping("key.vmd.ues_6", KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_K, KEY_CATEGORY);

    public static final KeyMapping Rolling = new KeyMapping("key.vmd.rolling", KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_J, KEY_CATEGORY);

    public static final KeyMapping Mission = new KeyMapping("key.vmd.mission_list", KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_L, KEY_CATEGORY);

    public static final KeyMapping NavigateSet = new KeyMapping("key.vmd.navigate_set", KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_G, KEY_CATEGORY);

    public static final KeyMapping TEAM = new KeyMapping("key.vmd.team_gui_open", KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_I, KEY_CATEGORY);

    public static final KeyMapping EquipActive = new KeyMapping("key.vmd.equip_active", KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_LEFT_ALT, KEY_CATEGORY);

    // 新键名避免旧 options.txt 中保存的单独 Alt 覆盖组合键。
    public static final KeyMapping ElementRoulette = new KeyMapping("key.vmd.element_roulette_ctrl", KeyConflictContext.IN_GAME,
            KeyModifier.CONTROL, InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_LEFT_ALT, KEY_CATEGORY);

    public static final KeyMapping SPACE = new KeyMapping("key.vmd.space", KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_SPACE, KEY_CATEGORY);

    public static final KeyMapping HTML_PROTOTYPE = new KeyMapping("key.vmd.html_prototype", KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_F10, KEY_CATEGORY);

}

