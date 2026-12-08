package com.egologic.mcextremo.trial.combat;

import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.Vec3d;

/** Presentation carries only the action and its start tick. Targeting stays on the server. */
public interface TrialWaveActor {
    long IDLE_CUE = 8L;
    enum Action {
        NONE(0, 0), ARRIVAL(0, 12), SWING(10, 7), LUNGE(13, 8), AIM(16, 8), SIDESTEP(18, 8), BITE(10, 6);

        public final int windup;
        public final int recovery;

        Action(int windup, int recovery) {
            this.windup = windup;
            this.recovery = recovery;
        }

        public int duration() { return windup + recovery; }

        public static Action decode(long cue) {
            return values()[(int) (cue & 7)];
        }
    }

    long mcextremo$cue();
    void mcextremo$arrive();
    void mcextremo$cancelAction();
    boolean mcextremo$queueShot(LivingEntity target, float strength);
    Vec3d mcextremo$lockedAim();
}
