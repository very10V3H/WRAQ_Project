package fun.wraq.process.func;

/** Horizontal offsets in Minecraft yaw coordinates (positive turns right). */
public enum RollDirection {
    FORWARD("rolling", 0),
    FRONT_RIGHT("rolling_front_right", 45),
    RIGHT("rolling_right", 90),
    BACK_RIGHT("rolling_back_right", 135),
    BACK("rolling_back", 180),
    BACK_LEFT("rolling_back_left", -135),
    LEFT("rolling_left", -90),
    FRONT_LEFT("rolling_front_left", -45);

    public final String animation;
    public final int yawOffset;

    RollDirection(String animation, int yawOffset) {
        this.animation = animation;
        this.yawOffset = yawOffset;
    }

    public static RollDirection fromKeys(boolean forward, boolean back, boolean left, boolean right) {
        if (forward == back) {
            if (left == right) return FORWARD;
            return left ? LEFT : RIGHT;
        }
        if (left == right) return forward ? FORWARD : BACK;
        if (forward) return left ? FRONT_LEFT : FRONT_RIGHT;
        return left ? BACK_LEFT : BACK_RIGHT;
    }

    public static RollDirection forAnimation(String id) {
        for (RollDirection direction : values()) {
            if (direction.animation.equals(id)) return direction;
        }
        return null;
    }
}
