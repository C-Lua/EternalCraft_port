package com.eternalcraft;

import net.minecraft.client.renderer.entity.state.ArmedEntityRenderState;

/** Client render data of a mod mob. */
final class MobState extends ArmedEntityRenderState {
    MobKind kind;
    int anim;
    /** Progress of the melee blow, 0 to 1. */
    float swing;
    float animTime;
    int prevAnim;
    float prevAnimTime;
    boolean headless;
    /** Headless and after someone: the arms flail. */
    boolean flailing;
    /** Spin length in ticks, or the rock/paper/scissors choice (1 to 3). */
    int extra;
    /** Turns the speech bubble toward the viewer. */
    float bubbleYaw;
}
