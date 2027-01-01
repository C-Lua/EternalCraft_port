package com.eternalcraft;

import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;

/** Special poses, applied after the walk animation. */
final class MobAnims {
    static void apply(ModelPart root, MobState state) {
        switch (state.kind) {
            case TITAN -> titan(root, state);
            case DECAYING_GIANT -> giant(root, state);
            case SKELETAL_WARRIOR -> warrior(root, state);
            case HUNDIR -> hundir(root, state);
            case ICE_ELEMENTAL -> iceElemental(root, state);
            case CRYPT_GUARDIAN -> cryptGuardian(root, state);
            case COLOSSUS -> colossus(root, state);
            case WRAITH -> wraith(root, state);
            case INFERNOS -> infernos(root, state);
            case NIGHTMARE, NIGHTMARE_GHOST -> nightmare(root, state);
            default -> { }
        }
    }

    /** Both arms and their scythes come down in one blow. */
    private static void nightmare(ModelPart root, MobState state) {
        if (state.swing <= 0.0F) return;
        float blow = Mth.sin(Mth.sqrt(state.swing) * Mth.PI);
        for (String name : state.kind.parts) {
            if (name.contains("arm")) root.getChild(name).xRot -= blow * 1.6F;
        }
    }

    /** 0 to 1 with soft start and end, between two times. */
    private static float ease(float time, float from, float to) {
        float p = Math.max(0.0F, Math.min(1.0F, (time - from) / (to - from)));
        return p * p * (3.0F - 2.0F * p);
    }

    private static float mix(float from, float to, float p) {
        return from + (to - from) * p;
    }

    private static void arm(ModelPart part, float x, float z, float p) {
        part.xRot = mix(part.xRot, x, p);
        part.zRot = mix(part.zRot, z, p);
    }

    /** Keeps a separate part (shoulder spike) attached to an arm turned sideways. */
    private static void follow(ModelPart part, ModelPart arm) {
        float cos = Mth.cos(arm.zRot), sin = Mth.sin(arm.zRot);
        float dx = part.x - arm.x, dy = part.y - arm.y;
        part.x = arm.x + dx * cos - dy * sin;
        part.y = arm.y + dx * sin + dy * cos;
        part.zRot += arm.zRot;
        part.xRot = arm.xRot;
    }

    /** How far the head tips back (0) and the arms spread (1) in each pose of Infernos, in radians. */
    private static float infernoTarget(int anim, int which) {
        return switch (anim) {
            case Anim.INF_RAGE -> which == 0 ? 0.5236F : 0.6283F;
            case Anim.INF_DOOM -> which == 0 ? 0.7854F : 1.0472F;
            case Anim.INF_BURN, Anim.INF_FIREBALL -> which == 0 ? 0.0F : 0.4488F;
            default -> 0.0F;
        };
    }

    private static float infernoSpeed(int anim, int which) {
        if (anim == Anim.INF_RAGE) return which == 0 ? 0.0524F : 0.0628F;
        return anim == Anim.INF_DOOM ? 0.0524F : 0.0314F;
    }

    /** The original raised or lowered these angles a little every tick. */
    private static float infernoAngle(MobState state, int which) {
        float before = Math.max(0.0F, state.prevAnimTime - state.animTime);
        float from = Math.min(infernoTarget(state.prevAnim, which), infernoSpeed(state.prevAnim, which) * before);
        float to = infernoTarget(state.anim, which);
        if (to == 0.0F) return Math.max(0.0F, from - 0.1047F * state.animTime);
        return Math.min(to, from + infernoSpeed(state.anim, which) * state.animTime);
    }

    private static void infernos(ModelPart root, MobState state) {
        float age = state.ageInTicks;
        float tip = infernoAngle(state, 0), spread = infernoAngle(state, 1);
        root.getChild("head").xRot -= tip;
        ModelPart right = root.getChild("rightarm"), left = root.getChild("leftarm");
        float sway = Mth.cos(age * 0.09F) * 0.05F + 0.05F, bob = Mth.sin(age * 0.067F) * 0.05F;
        right.zRot += spread + sway;
        left.zRot -= spread + sway;
        right.xRot += bob;
        left.xRot -= bob;
        // shoulders and spikes move with their arm
        root.getChild("shoulder").xRot = right.xRot;
        root.getChild("spike").xRot = right.xRot;
        root.getChild("shoulder2").xRot = left.xRot;
        root.getChild("spike2").xRot = left.xRot;
        root.getChild("shoulder").zRot += right.zRot;
        root.getChild("spike").zRot += right.zRot;
        root.getChild("shoulder2").zRot += left.zRot;
        root.getChild("spike2").zRot += left.zRot;
    }

    private static void titan(ModelPart root, MobState state) {
        if (state.anim != Anim.ARMS_OPEN && state.anim != Anim.JUMP) return;
        float t = state.animTime;
        ModelPart right = root.getChild("rightarm"), left = root.getChild("leftarm");
        ModelPart head = root.getChild("head");
        if (state.anim == Anim.ARMS_OPEN) {
            boolean meteors = state.extra == 1;
            int end = meteors ? BossAttacks.METEOR_CAST : BossAttacks.CREEPER_CAST;
            float p = ease(t, 0, meteors ? 15 : 7) * (1.0F - ease(t, end - (meteors ? 10 : 7), end));
            float shake = Mth.sin(t * 1.7F) * 0.06F * p;
            arm(right, 0.0F, 1.75F + shake, p);
            arm(left, 0.0F, -1.75F - shake, p);
            head.xRot -= 0.55F * p;
        } else {
            float p = ease(t, 0, 6);
            arm(right, -2.9F, 0.25F, p);
            arm(left, -2.9F, -0.25F, p);
            root.getChild("rightleg").xRot = mix(0.0F, -0.7F, p);
            root.getChild("leftleg").xRot = mix(0.0F, 0.4F, p);
        }
        for (String suffix : new String[]{"", "2", "3"}) {
            follow(root.getChild("rightarmspike" + suffix), right);
            follow(root.getChild("leftarmspike" + suffix), left);
        }
    }

    /** Swings a tilted part around the hip without changing how it sits relative to the rest of the leg. */
    private static void swing(ModelPart part, float angle) {
        var euler = new org.joml.Quaternionf().rotationX(angle)
            .mul(new org.joml.Quaternionf().rotationZYX(part.zRot, part.yRot, part.xRot))
            .getEulerAnglesZYX(new org.joml.Vector3f());
        part.xRot = euler.x;
        part.yRot = euler.y;
        part.zRot = euler.z;
    }

    private static void giant(ModelPart root, MobState state) {
        float step = Mth.cos(state.walkAnimationPos * 0.6662F) * Math.min(1.0F, state.walkAnimationSpeed) * 0.7F;
        for (String name : new String[]{"rightleg", "rightleg2", "rightfoot"}) swing(root.getChild(name), step);
        for (String name : new String[]{"leftleg", "leftfoot"}) swing(root.getChild(name), -step);
        if (state.anim == Anim.BEAM) {
            // leans in with the head up while channelling
            float p = ease(state.animTime, 0, 8);
            for (String name : new String[]{"body", "bodyup", "plagueshape"}) root.getChild(name).xRot += 0.2F * p;
            root.getChild("head").xRot -= 0.3F * p;
            for (String name : new String[]{"rightarm", "rightshoulder", "leftarm", "leftshoulder"}) {
                root.getChild(name).xRot = 0.5F * p;
            }
        }
        if (state.anim == Anim.BEAM && state.animTime < 30) {
            // trembles and swells while charging
            float charge = state.animTime / 30.0F;
            root.getChild("plagueshape").y += Mth.sin(state.animTime * 1.6F) * 1.5F * charge;
            root.getChild("head").zRot += Mth.sin(state.animTime * 1.9F) * 0.15F * charge;
        }
        // the plague growth always throbs a little
        root.getChild("plagueshape").y += Mth.sin(state.ageInTicks * 0.15F) * 0.4F;
        if (state.anim != Anim.POISON) return;
        float t = state.animTime;
        float raise = ease(t, 0, 24), slam = ease(t, 27, 32), back = ease(t, 36, 45);
        float angle = mix(mix(0.0F, -2.7F, raise), -0.5F, slam) * (1.0F - back);
        float lean = mix(mix(0.0F, -0.2F, raise), 0.55F, slam) * (1.0F - back);
        for (String name : new String[]{"rightarm", "rightshoulder", "leftarm", "leftshoulder"}) {
            root.getChild(name).xRot = angle;
        }
        for (String name : new String[]{"body", "bodyup", "head", "plagueshape"}) {
            root.getChild(name).xRot += lean;
        }
        float swell = Mth.sin(t * 1.4F) * raise * (1.0F - slam);
        root.getChild("plagueshape").y += swell * 1.5F;
        root.getChild("head").zRot += swell * 0.12F;
    }

    /** How fully the spin pose is in place (arms rise at the start and drop at the end). */
    static float spinWeight(MobState state) {
        return ease(state.animTime, 0, 6) * (1.0F - ease(state.animTime, state.extra - 5, state.extra));
    }

    /**
     * Body angle of the spin: starts slow, speeds up for 1 s, holds, then brakes in half a second.
     * The top speed is adjusted so that it always stops facing forward.
     */
    private static float spinAngle(float time, int length) {
        final float slow = 0.12F, rise = 20.0F, brake = 10.0F;
        float span = length - rise * 2.0F / 3.0F - brake / 2.0F;
        float start = slow * rise * 2.0F / 3.0F;
        int turns = Math.max(1, Math.round((start + 0.9F * span) / Mth.TWO_PI));
        float top = (turns * Mth.TWO_PI - start) / span;
        float t = Math.min(time, length);
        if (t < rise) return slow * t + (top - slow) * t * t * t / (3.0F * rise * rise);
        float risen = slow * rise + (top - slow) * rise / 3.0F;
        float angle = risen + top * (Math.min(t, length - brake) - rise);
        float u = Math.max(0.0F, t - (length - brake));
        return angle + top * (u - u * u / (2.0F * brake));
    }

    /** Speech bubbles of rock, paper, scissors: dots while shaking, then the choice. */
    private static void bubbles(ModelPart root, MobState state) {
        String[] names = {"bubble_dots", "bubble_rock", "bubble_paper", "bubble_scissors"};
        int shown = state.anim != Anim.RPS ? -1 : state.animTime < 36 ? 0 : state.extra;
        for (int i = 0; i < names.length; i++) {
            ModelPart bubble = root.getChild(names[i]);
            bubble.visible = i == shown && state.deathTime <= 0;
            bubble.yRot = state.bubbleYaw;
        }
    }

    private static final float DANCE_END = 95.0F;

    private static void warrior(ModelPart root, MobState state) {
        ModelPart right = root.getChild("rightarm"), left = root.getChild("leftarm");
        ModelPart head = root.getChild("head");
        // the skull bursts when it dies
        head.visible = !state.headless && state.deathTime <= 0;
        bubbles(root, state);
        float t = state.animTime;
        if (state.anim == Anim.SPIN) {
            // whole body turns with the sword held out
            float p = spinWeight(state);
            root.yRot = spinAngle(t, state.extra);
            // both arms stretched forward, hands together on the sword
            arm(right, -1.5F, 0.0F, p);
            arm(left, -1.5F, 0.0F, p);
            right.yRot = -0.55F * p;
            left.yRot = 0.55F * p;
            head.xRot -= 0.15F * p;
            // hammer-thrower stance: hips pushed back, chest toward the sword, feet where they were
            float lean = 0.45F * p, back = 4.0F * p;
            ModelPart body = root.getChild("body");
            body.z += back;
            body.xRot += lean;
            for (ModelPart part : new ModelPart[]{head, right, left}) {
                float height = 12.0F - part.y; // above the hips
                part.y += height * (1.0F - Mth.cos(lean));
                part.z += back - height * Mth.sin(lean);
            }
            for (String name : new String[]{"rightleg", "leftleg"}) {
                ModelPart leg = root.getChild(name);
                leg.z += back;
                leg.xRot -= 0.34F * p;
                leg.y += 0.6F * p;
            }
        } else if (state.anim == Anim.RPS) {
            right.xRot = t < 36 ? -0.9F - Math.abs(Mth.sin(t * Mth.PI / 12.0F)) * 0.8F : -1.4F;
            right.yRot = -0.15F;
            right.zRot = 0;
        } else if (state.anim == Anim.CLAP) {
            float close = 0.05F + Math.abs(Mth.sin(t * Mth.PI / 8.0F)) * 0.38F;
            arm(right, -1.45F, 0.0F, 1.0F);
            arm(left, -1.45F, 0.0F, 1.0F);
            right.yRot = -close;
            left.yRot = close;
            head.xRot += Mth.sin(t * Mth.PI / 8.0F) * 0.12F - 0.1F;
        } else if (state.anim == Anim.DANCE) {
            // one long sweep: arms open, head up and a step out, while the sword twirls
            float p = ease(t, 0, 8) * (1.0F - ease(t, DANCE_END - 10, DANCE_END));
            float wave = Math.abs(Mth.sin(t / 30.0F));
            float sway = Mth.sin(t / 15.0F);
            arm(right, -wave * Mth.HALF_PI, wave * 2.2F, p);
            arm(left, -wave * Mth.HALF_PI, -Math.max(0.0F, sway) * Mth.HALF_PI, p);
            head.xRot -= wave * 0.31F * p;
            head.zRot = sway * 0.1F * p;
            root.getChild("body").yRot = sway * 0.12F * p;
            root.getChild("rightleg").xRot -= wave * 1.1F * p;
            root.getChild("leftleg").zRot -= wave * 0.16F * p;
        } else if (state.anim == Anim.CHEER) {
            // both arms up, shaking, with two small hops
            float p = ease(t, 0, 7) * (1.0F - ease(t, 32, 40));
            float shake = Mth.sin(t) * 0.25F;
            arm(right, -Mth.PI + 0.25F, 0.5F - shake, p);
            arm(left, -Mth.PI + 0.25F, -0.5F + shake, p);
            head.xRot -= 0.35F * p;
            root.y -= Math.abs(Mth.sin(t * Mth.PI / 16.0F)) * 3.0F * p;
        } else if (state.anim == Anim.BORED) {
            // slumps and slowly shakes its head
            float p = ease(t, 0, 12);
            arm(right, 0.15F, 0.05F, p);
            arm(left, 0.15F, -0.05F, p);
            head.xRot += 0.4F * p;
            head.yRot += Mth.sin(t * 0.25F) * 0.35F * p * (1.0F - ease(t, 45, 55));
        } else if (state.flailing && state.anim == Anim.NONE) {
            float a = state.ageInTicks * 0.5F;
            right.xRot = Mth.sin(a) * 2.0F - 1.0F;
            right.zRot = -Mth.cos(a) * 0.5F;
            left.xRot = Mth.cos(a);
            left.zRot = -Mth.sin(a) * 0.25F;
            ModelPart body = root.getChild("body");
            body.xRot = Mth.sin(a) / 4.5F;
            body.zRot = -Mth.cos(a) / 5.0F;
        } else if (state.anim == Anim.FUME) {
            // trembles with rage, then swings at the winner's skull
            if (t < 24) {
                head.yRot += Mth.sin(t * 2.1F) * 0.3F;
                root.x = Mth.sin(t * 2.7F) * 0.5F;
            }
            float raise = ease(t, 20, 28), strike = ease(t, 29, 33), back = ease(t, 40, 48);
            right.xRot = mix(mix(0.0F, -2.8F, raise), -1.2F, strike) * (1.0F - back);
        } else if (state.anim == Anim.PANIC) {
            float fall = ease(t, 80, 90) * (1.0F - ease(t, 120, 135));
            float flail = 1.0F - ease(t, 80, 90);
            if (t < 90) {
                arm(right, -2.8F + Mth.sin(t * 1.3F) * 0.5F, 0.3F, flail);
                arm(left, -2.8F - Mth.sin(t * 1.3F) * 0.5F, -0.3F, flail);
            }
            // face down, pivoting on the feet
            float angle = fall * (Mth.PI / 2);
            root.xRot = angle;
            root.y += 24.0F - 24.0F * Mth.cos(angle) - 2.0F * Mth.sin(angle);
            root.z -= 24.0F * Mth.sin(angle);
        } else if (state.anim == Anim.JUGGLE) {
            right.xRot = -1.1F + Mth.sin(t * 0.63F) * 0.6F;
            left.xRot = -1.1F - Mth.sin(t * 0.63F) * 0.6F;
            root.getChild("head").xRot = -0.35F + Mth.sin(t * 0.21F) * 0.15F;
        } else if (state.anim == Anim.SIXSEVEN) {
            // the two hands bob up and down in turns
            float bob = Mth.sin(t * 0.7F);
            right.xRot = -1.25F + bob * 0.45F;
            left.xRot = -1.25F - bob * 0.45F;
            right.yRot = 0.2F;
            left.yRot = -0.2F;
            root.getChild("head").zRot = bob * 0.15F;
        } else if (state.anim == Anim.ANGRY) {
            // shakes its head, then swings at the other one's skull
            if (t < 22) root.getChild("head").yRot = Mth.sin(t * 0.9F) * 0.5F;
            float raise = ease(t, 22, 30), strike = ease(t, 30, 34), back = ease(t, 40, 48);
            right.xRot = mix(mix(0.0F, -2.8F, raise), -1.2F, strike) * (1.0F - back);
        } else if (state.anim == Anim.DUEL) {
            // flourish, raise, clash, and repeat once
            float c = t % 30.0F;
            if (c < 16) {
                arm(right, -1.5F, 0.15F, ease(c, 0, 3));
                right.zRot += Mth.sin(c * 0.8F) * 0.5F;
                left.xRot = -0.3F;
            } else {
                float raise = ease(c, 16, 21), strike = ease(c, 22, 25);
                right.xRot = mix(mix(-1.5F, -2.6F, raise), -0.9F, strike);
                right.yRot = -0.35F * strike;
                root.getChild("body").yRot = -0.2F * strike;
            }
        }
    }

    private static void iceElemental(ModelPart root, MobState state) {
        ModelPart right = root.getChild("rightarm"), left = root.getChild("leftarm");
        if (state.anim == Anim.ICE_CAST) {
            float t = state.animTime;
            // the hands stay together; each throw pushes them forward
            float c = t % 40.0F;
            float join = ease(t, 0, 14), shot = ease(c, 18, 21) * (1.0F - ease(c, 24, 32));
            // hands meet low, in front of the middle of the body
            arm(right, -1.25F - 0.3F * shot, 0.0F, join);
            arm(left, -1.25F - 0.3F * shot, 0.0F, join);
            right.yRot = -0.68F * join;
            left.yRot = 0.68F * join;
        }
        // the wristlets are separate parts: they copy their arm so they never come off
        attach(root.getChild("rightwristlet"), right);
        attach(root.getChild("leftwristlet"), left);
    }

    private static void attach(ModelPart part, ModelPart arm) {
        part.xRot = arm.xRot;
        part.yRot = arm.yRot;
        part.zRot = arm.zRot;
    }

    private static void cryptGuardian(ModelPart root, MobState state) {
        if (state.anim != Anim.CAST) return;
        float t = state.animTime;
        float raise = ease(t, 0, 3) * (1.0F - ease(t, 8, 12));
        arm(root.getChild("rightarm"), -2.7F, 0.2F, raise);
        arm(root.getChild("leftarm"), -2.7F, -0.2F, raise);
    }

    private static void colossus(ModelPart root, MobState state) {
        ModelPart right = root.getChild("rightarm"), left = root.getChild("leftarm");
        ModelPart head = root.getChild("head");
        float t = state.animTime;
        // original ModelColossus: arms that breathe while standing
        float sway = Mth.cos(state.ageInTicks * 0.09F) * 0.05F, nod = Mth.sin(state.ageInTicks * 0.067F) * 0.05F;
        right.zRot += sway;
        left.zRot -= sway;
        right.xRot += nod;
        left.xRot -= nod;
        if (state.anim == Anim.RISE) {
            float up = ease(t, 5, 40), roar = ease(t, 38, 44) * (1.0F - ease(t, 46, 50));
            root.y += 40.0F * (1.0F - up);
            root.x += Mth.sin(t * 2.4F) * 0.5F * (1.0F - up);
            head.xRot += 0.5F * (1.0F - up) - 0.6F * roar;
            arm(right, -0.4F, 1.5F, roar);
            arm(left, -0.4F, -1.5F, roar);
        } else if (state.anim == Anim.ROCKFALL) {
            // arms raised to the sides, 30 degrees in half a second
            float angle = 0.5236F * Math.min(1.0F, t / 10.0F);
            right.zRot = angle;
            left.zRot = -angle;
        } else if (state.anim == Anim.SAND) {
            // both arms straight ahead
            float angle = 1.5708F * Math.min(1.0F, t / 25.0F);
            right.xRot = -angle;
            left.xRot = -angle;
        } else if (state.anim == Anim.AVALANCHE || state.anim == Anim.ERUPT) {
            // head thrown back and arms open
            float angle = 0.5236F * Math.min(1.0F, t / 10.0F);
            head.xRot -= angle;
            right.zRot = angle;
            left.zRot = -angle;
        }
        attach(root.getChild("rightshoulder"), right);
        attach(root.getChild("leftshoulder"), left);
    }

    /** Floats above the ground with the legs hanging. */
    private static void wraith(ModelPart root, MobState state) {
        root.y += -9.0F + Mth.sin(state.ageInTicks * 0.1F) * 2.0F;
        // arms held out in front, without the walking swing
        float sway = Mth.sin(state.ageInTicks * 0.07F) * 0.06F;
        arm(root.getChild("rightarm"), -1.5F + sway, 0.0F, 1.0F);
        arm(root.getChild("leftarm"), -1.5F - sway, 0.0F, 1.0F);
        for (String name : new String[]{"rightleg", "leftleg"}) {
            root.getChild(name).xRot = 0.2F + Mth.sin(state.ageInTicks * 0.08F) * 0.08F;
        }
    }

    /** Ticks a Hundir pose takes to melt into the next one. */
    private static final float HUNDIR_BLEND = 8.0F;
    // pose slots: arm pitch, arm spread, arm inward turn, height (positive is down), head pitch, head lock, shake
    private static final int AX = 0, AZ = 1, AY = 2, HEIGHT = 3, HEAD = 4, LOCK = 5, SHAKE = 6;

    /**
     * Arm and head poses. Blast, vortex, hail, frost ray, final spell and walking come from the
     * original ModelIceBoss; dormant, waking, cascade and death are the port's own.
     */
    private static float[] hundirPose(int anim, float t, float age, float walk) {
        float breathe = Mth.sin(age * 0.08F) * 0.05F;
        // original walk: the arms open a little and trail back as he moves
        float stride = 0.39F * Math.min(1.0F, walk);
        float[] p = {-stride, 0.08F + breathe + stride, 0, Mth.sin(age * 0.1F) * 1.2F, 0, 0, 0};
        switch (anim) {
            case Anim.DORMANT -> {
                p[AX] = -0.35F;
                p[AZ] = 0;
                p[HEIGHT] = 9;
                p[HEAD] = 0.65F;
                p[LOCK] = 1;
            }
            case Anim.WAKING -> {
                // slumped while he speaks (the head stirs), standing only during the last word of start.ogg
                float stir = ease(t, 45, 160), rise = ease(t, Hundir.RISE_AT, Hundir.RISE_END);
                float roar = ease(t, 222, 236) * (1.0F - ease(t, 244, 252));
                p[HEIGHT] = mix(9, 0, rise);
                p[AX] = mix(-0.35F, 0, rise);
                p[AZ] = 1.6F * roar;
                p[HEAD] = mix(mix(0.65F, 0.35F, stir), 0, rise) - 0.5F * roar;
                p[LOCK] = 1;
                if (t >= Hundir.RISE_AT) p[SHAKE] = Mth.sin(t * 2.3F) * 0.6F * (1.0F - rise);
            }
            case Anim.BLAST -> {
                // original animateIceBlast: arms drawn out and back, snapped forward at the throw, recoil
                float draw = Mth.cos((Math.min(t, 29) + 15.0F) / 20.0F * (Mth.PI / 2));
                float snap = -Mth.sin((Math.max(50, Math.min(t, 59)) - 32.0F) / 4.0F * (Mth.PI / 2));
                float q = ease(t, 48, 52);
                p[AX] = mix(-draw * Mth.PI / 10, snap * Mth.PI / 5, q);
                p[AZ] = mix(0.08F - draw * Mth.PI / 3, snap * Mth.PI / 5, q);
                p[HEIGHT] -= 2 * ease(t, 0, 45) * (1.0F - q);
            }
            case Anim.VORTEX -> {
                // original: slow opening on the first vortex; the final spell keeps the arms wide, head back
                p[AZ] = 0.08F + Math.abs(Mth.sin(t / 40.0F * Mth.PI / 4)) / 2;
                p[AX] = 0;
                p[HEIGHT] -= 3 * ease(t, 0, 14);
            }
            case Anim.HAIL -> {
                // original animateHail: arms and face rise together to the sky and come back down
                float up = Math.abs(Mth.sin(t / 40.0F * Mth.PI / 4));
                p[AX] = 0;
                p[AZ] = 0.08F + up;
                p[HEAD] = -up;
            }
            case Anim.PUSH, Anim.FREEZE -> {
                // original animateFrostRay: both arms thrust 45 degrees forward and held
                float q = ease(t, 0, 8);
                p[AX] = -0.785F * q;
                p[AZ] = 0.08F + breathe;
                p[AY] = 0.25F * q;
                if (anim == Anim.PUSH && t >= 20) p[AX] += Mth.sin(t * 2.6F) * 0.05F; // recoil
                if (anim == Anim.FREEZE) {
                    p[HEAD] = -0.25F * ease(t, 0, 28) * (1.0F - ease(t, 30, 36));
                    if (t >= 30) p[SHAKE] = Mth.sin(t * 2.6F) * 0.3F;
                }
            }
            case Anim.CASCADE -> {
                float raise = ease(t, 0, 14) * (1.0F - ease(t, 44, 52));
                float toss = ease(t, 17, 21) * (1.0F - ease(t, 24, 32)) + ease(t, 37, 41) * (1.0F - ease(t, 44, 52));
                p[AZ] = mix(p[AZ], 2.0F, raise) - 1.0F * toss;
                p[AX] = -1.3F * toss;
                p[HEAD] = -0.3F * raise + 0.3F * toss;
            }
            case Anim.CHASE -> {
                p[AX] = -0.39F;
                p[AZ] = 0.47F;
                p[HEIGHT] -= 5 * ease(t, 0, 12);
                // the arms take turns pumping while he rushes
                if (t % 30 < 10) p[AX] -= Mth.sin((t % 30) / 10.0F * Mth.PI) * 1.4F;
            }
            case Anim.ENRAGE -> {
                // original animateAbsoluteZero: a surge between ticks 15 and 30, then arms wide and head back
                float surge = ease(t, 12, 18) * (1.0F - ease(t, 28, 36));
                float open = mix(0.91F, 1.6F, surge) * ease(t, 0, 12);
                p[AX] = 0;
                p[AZ] = 0.08F + open;
                p[HEAD] = -open / 3;
                p[HEIGHT] -= 7 * ease(t, 0, 40);
                p[SHAKE] = Mth.sin(t * 2.4F) * 0.4F;
            }
            case Anim.DYING -> {
                p[AX] = 0;
                p[AZ] = 0.08F;
                p[HEIGHT] = 0;
                p[LOCK] = 1;
            }
            default -> { }
        }
        return p;
    }

    private static void hundir(ModelPart root, MobState state) {
        ModelPart head = root.getChild("head");
        ModelPart[] right = parts(root, "rightshoulder", "rightarm", "rightwristlet", "rightspike");
        ModelPart[] left = parts(root, "leftshoulder", "leftarm", "leftwristlet", "leftspike");
        float age = state.ageInTicks, walk = state.walkAnimationSpeed;
        float[] pose = hundirPose(state.anim, state.animTime, age, walk);
        float in = ease(state.animTime, 0, HUNDIR_BLEND);
        if (in < 1.0F && state.prevAnim != state.anim) {
            float[] from = hundirPose(state.prevAnim, state.prevAnimTime, age, walk);
            for (int i = 0; i < pose.length; i++) pose[i] = mix(from[i], pose[i], in);
        }
        if (state.anim == Anim.VORTEX && state.extra == 1) {
            float wide = ease(state.animTime, 0, 20);
            pose[AZ] = mix(pose[AZ], 0.99F, wide);
            pose[HEAD] = -0.3F * wide;
        }
        for (int i = 0; i < 4; i++) {
            // original proportions: shoulders turn a bit less than the arms; spikes ride the arms
            float share = i == 0 ? 1.0F / 1.2F : 1.0F;
            float spread = i == 3 ? Math.min(pose[AZ], 1.6F) : pose[AZ] * share;
            right[i].xRot = left[i].xRot = pose[AX] * share;
            right[i].yRot = -pose[AY];
            left[i].yRot = pose[AY];
            if (i == 3) { // the spikes keep their own tilt
                right[i].zRot += spread;
                left[i].zRot -= spread;
            } else {
                right[i].zRot = spread;
                left[i].zRot = -spread;
            }
        }
        head.xRot = head.xRot * (1.0F - pose[LOCK]) + pose[HEAD];
        head.yRot *= 1.0F - pose[LOCK];
        root.x += pose[SHAKE];
        root.y += pose[HEIGHT];
        float shard = state.anim == Anim.DORMANT ? 2.0F : Mth.sin(age * 0.17F) * 1.5F;
        root.getChild("leftshard").y += shard;
        root.getChild("rightshard").y -= state.anim == Anim.DORMANT ? -2.0F : shard;
    }

    private static ModelPart[] parts(ModelPart root, String... names) {
        ModelPart[] found = new ModelPart[names.length];
        for (int i = 0; i < names.length; i++) found[i] = root.getChild(names[i]);
        return found;
    }
}
