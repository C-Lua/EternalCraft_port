package com.eternalcraft;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.client.core.registries.ClientRegistries;
import net.minecraft.client.model.ArmedModel;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.client.renderer.entity.state.ArmedEntityRenderState;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.renderer.entity.layers.EnergySwirlLayer;
import net.minecraft.client.renderer.entity.layers.EyesLayer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.bus.BusGroup;
import net.minecraftforge.registries.DeferredRegister;

public final class ClientMobs {
    private static final Map<MobKind, Supplier<LayerDefinition>> MODELS = Map.ofEntries(Map.entry(MobKind.ASSASSIN, EternalModels::assassin), Map.entry(MobKind.GHOUL, EternalModels::ghoul), Map.entry(MobKind.STONE_CREEPER, EternalModels::stone_creeper), Map.entry(MobKind.WRAITH, EternalModels::wraith), Map.entry(MobKind.DECAYING_GIANT, EternalModels::decaying_giant), Map.entry(MobKind.FEL_GUARD, EternalModels::fel_guard), Map.entry(MobKind.NETHER_HOUND, EternalModels::nether_hound), Map.entry(MobKind.ICE_ELEMENTAL, EternalModels::ice_elemental), Map.entry(MobKind.SKELETAL_WARRIOR, EternalModels::skeletal_warrior), Map.entry(MobKind.CRYPT_GUARDIAN, EternalModels::crypt_guardian), Map.entry(MobKind.TITAN, EternalModels::titan), Map.entry(MobKind.NIGHTMARE, EternalModels::nightmare), Map.entry(MobKind.JUGGERNAUT, EternalModels::juggernaut), Map.entry(MobKind.COLOSSUS, EternalModels::colossus), Map.entry(MobKind.HUNDIR, EternalModels::hundir), Map.entry(MobKind.INFERNOS, EternalModels::infernos), Map.entry(MobKind.REAPER, EternalModels::assassin), Map.entry(MobKind.LEVIATHAN, EternalModels::assassin), Map.entry(MobKind.SPIRIT_WALKER, EternalModels::ghoul), Map.entry(MobKind.NIGHTMARE_GHOST, EternalModels::nightmare));

    private static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(EternalCraft.MODID, path);
    }

    private static ModelLayerLocation layer(MobKind kind) {
        return new ModelLayerLocation(id(kind.id), "main");
    }

    private static final ModelLayerLocation AURA = new ModelLayerLocation(id("hundir"), "aura");

    private static final ModelLayerLocation TITAN_AURA = new ModelLayerLocation(id("titan"), "aura");

    private static final ModelLayerLocation INFERNOS_AURA = new ModelLayerLocation(id("infernos"), "aura");

    /** Energy swirl of a charged creeper: blue on the enraged Hundir, white on the Titan while he calls meteors. */
    private static final class AuraLayer extends EnergySwirlLayer<MobState, Model> {
        private final Model aura;
        private final String texture;

        AuraLayer(Renderer renderer, EntityRendererProvider.Context context, MobKind kind) {
            super(renderer);
            this.texture = kind.id + "_aura";
            this.aura = new Model(context.bakeLayer(kind == MobKind.TITAN ? TITAN_AURA
                : kind == MobKind.INFERNOS ? INFERNOS_AURA : kind == MobKind.NIGHTMARE ? NIGHTMARE_AURA : AURA), kind.parts);
        }

        @Override
        protected boolean isPowered(MobState state) {
            return state.extra == 1 && (state.kind != MobKind.TITAN || state.anim == Anim.ARMS_OPEN);
        }

        @Override
        protected float xOffset(float age) {
            return age * 0.01F;
        }

        @Override
        protected Identifier getTextureLocation() {
            return id("textures/entity/" + texture + ".png");
        }

        @Override
        protected Model model() {
            return aura;
        }
    }

    /** Eyes that shine in the dark, like an Enderman's. */
    private static final class GlowingEyes extends EyesLayer<MobState, Model> {
        private final RenderType type;

        GlowingEyes(Renderer renderer, String texture) {
            super(renderer);
            this.type = RenderTypes.eyes(id("textures/entity/" + texture + ".png"));
        }

        @Override
        public RenderType renderType() {
            return type;
        }
    }

    private static final ModelLayerLocation NIGHTMARE_AURA = new ModelLayerLocation(id("nightmare"), "aura");

    private static void layers(EntityRenderersEvent.RegisterLayerDefinitions event) {
        MODELS.forEach((kind, model) -> event.registerLayerDefinition(layer(kind), model));
        event.registerLayerDefinition(AURA, () -> EternalModels.hundirShape(new CubeDeformation(0.6F)));
        event.registerLayerDefinition(NIGHTMARE_AURA, () -> EternalModels.nightmareShape(new CubeDeformation(0.4F)));
        event.registerLayerDefinition(TITAN_AURA, () -> EternalModels.titanShape(new CubeDeformation(0.6F)));
        event.registerLayerDefinition(INFERNOS_AURA, () -> EternalModels.infernosShape(new CubeDeformation(0.4F)));
    }

    /** In 26.4 renderers are a client registry, keyed by the entity id. */
    static void register(BusGroup bus) {
        DeferredRegister<EntityRendererProvider<?>> renderers =
            DeferredRegister.create(ClientRegistries.ENTITY_RENDERER, EternalCraft.MODID);
        for (MobKind kind : MobKind.values()) {
            renderers.register(kind.id, () -> (EntityRendererProvider<EternalMob>) context -> new Renderer(context, kind));
        }
        renderers.register(bus);
        EntityRenderersEvent.RegisterLayerDefinitions.BUS.addListener(ClientMobs::layers);
    }

    private static final class Model extends EntityModel<MobState> implements ArmedModel<MobState> {
        private final String[] names;

        Model(ModelPart root, String[] names) {
            super(root);
            this.names = names;
        }

        @Override
        public void translateToHand(MobState state, HumanoidArm arm, PoseStack poseStack) {
            root().translateAndRotate(poseStack);
            // empty hands: the sword is put away for these
            if (state.kind == MobKind.SKELETAL_WARRIOR
                    && (state.anim == Anim.RPS || state.anim == Anim.CLAP)) {
                poseStack.scale(0.0F, 0.0F, 0.0F);
                return;
            }
            if (state.kind == MobKind.SKELETAL_WARRIOR && state.anim == Anim.SPIN && arm == HumanoidArm.RIGHT) {
                // the hilt follows the right hand and moves to the middle, between both hands, blade ahead
                ModelPart hand = root().getChild("rightarm");
                // where the grip sits inside the arm, turned like the arm
                var grip = new org.joml.Quaternionf().rotationZYX(hand.zRot, hand.yRot, hand.xRot)
                    .transform(new org.joml.Vector3f(-1.0F, 8.56F, -0.67F));
                float x = (hand.x + grip.x) * (1.0F - MobAnims.spinWeight(state));
                poseStack.translate((x + 1.0F) / 16.0F, (hand.y + grip.y - 8.56F) / 16.0F,
                    (hand.z + grip.z + 0.67F) / 16.0F);
                // rolls the sword 90 degrees around its own blade, so the edge leads the spin
                // then tips the blade up a little
                var euler = new org.joml.Quaternionf()
                    .rotationX(-0.26F * MobAnims.spinWeight(state))
                    .rotateAxis(Mth.HALF_PI * MobAnims.spinWeight(state), 0.0F, 0.1736F, -0.9848F)
                    .getEulerAnglesZYX(new org.joml.Vector3f());
                var roll = new ModelPart(java.util.List.of(), Map.of());
                roll.x = -1.0F;
                roll.y = 8.56F;
                roll.z = -0.67F;
                roll.xRot = euler.x;
                roll.yRot = euler.y;
                roll.zRot = euler.z;
                roll.translateAndRotate(poseStack);
                poseStack.translate(1.0F / 16.0F, -8.56F / 16.0F, 0.67F / 16.0F);
                return;
            }
            root().getChild(arm == HumanoidArm.RIGHT ? "rightarm" : "leftarm").translateAndRotate(poseStack);
            // the dance twirls the sword around the grip; it ends on whole turns
            if (state.kind == MobKind.SKELETAL_WARRIOR && state.anim == Anim.DANCE && arm == HumanoidArm.RIGHT) {
                float turns = Math.min(1.0F, state.animTime / 95.0F);
                float angle = turns * turns * (3.0F - 2.0F * turns) * 10.0F * Mth.TWO_PI;
                poseStack.translate(-1.0F / 16.0F, 8.56F / 16.0F, -0.67F / 16.0F);
                poseStack.mulPose(new org.joml.Matrix4f().rotation(new org.joml.Quaternionf().rotationAxis(angle,
                    new org.joml.Vector3f(1.0F, 0.3F, -0.4F).normalize())));
                poseStack.translate(1.0F / 16.0F, -8.56F / 16.0F, 0.67F / 16.0F);
            }
        }

        @Override
        public void setupAnim(MobState state) {
            super.setupAnim(state);
            for (String name : names) {
                ModelPart part = root().getChild(name);
                boolean right = name.contains("right") || name.equals("leg1") || name.equals("leg4");
                float phase = right ? 0.0F : (float) Math.PI;
                float swing = Mth.cos(state.walkAnimationPos * 0.6662F + phase) * state.walkAnimationSpeed;
                if (name.contains("head")) {
                    part.yRot += state.yRot * Mth.DEG_TO_RAD;
                    part.xRot += state.xRot * Mth.DEG_TO_RAD;
                } else if (name.contains("leg") && state.kind != MobKind.DECAYING_GIANT) {
                    part.xRot += swing * 1.4F;
                } else if (name.contains("arm") && state.kind != MobKind.NIGHTMARE
                        && state.kind != MobKind.NIGHTMARE_GHOST) {
                    part.xRot -= swing;
                }
            }
            MobAnims.apply(root(), state);
        }
    }

    private static final class Renderer extends MobRenderer<EternalMob, MobState, Model> {
        private final Identifier texture;
        private final float size;
        private final ItemModelResolver items;

        Renderer(EntityRendererProvider.Context context, MobKind kind) {
            super(context, new Model(context.bakeLayer(layer(kind)), kind.parts), 0.5F * kind.scale);
            this.texture = id("textures/entity/" + kind.id + ".png");
            this.size = kind.scale;
            this.items = context.getItemModelResolver();
            if (kind == MobKind.HUNDIR || kind == MobKind.TITAN || kind == MobKind.INFERNOS
                    || kind == MobKind.NIGHTMARE) addLayer(new AuraLayer(this, context, kind));
            if (kind == MobKind.INFERNOS) addLayer(new GlowingEyes(this, "infernos_eyes"));
            if (kind == MobKind.NIGHTMARE || kind == MobKind.NIGHTMARE_GHOST) {
                addLayer(new GlowingEyes(this, "nightmare_eyes"));
            }
            // the Assassin texture is only two eyes: no shadow to give it away
            if (kind == MobKind.ASSASSIN) this.shadowRadius = 0.0F;
            if (kind == MobKind.SKELETAL_WARRIOR
                    || kind == MobKind.CRYPT_GUARDIAN || kind == MobKind.REAPER || kind == MobKind.FEL_GUARD
                    || kind == MobKind.INFERNOS) {
                addLayer(new ItemInHandLayer<>(this));
            }
        }

        /** The eyes of the Assassin shine in the dark. */
        @Override
        protected int getBlockLightLevel(EternalMob mob, net.minecraft.core.BlockPos pos) {
            return mob.kind == MobKind.ASSASSIN && mob.extra() != 1 || mob.kind == MobKind.HUNDIR && mob.extra() == 2 ? 15 : super.getBlockLightLevel(mob, pos);
        }

        @Override
        public MobState createRenderState() {
            return new MobState();
        }

        @Override
        public void extractRenderState(EternalMob mob, MobState state, float partialTick) {
            super.extractRenderState(mob, state, partialTick);
            ArmedEntityRenderState.extractArmedEntityRenderState(mob, state, items, partialTick);
            state.kind = mob.kind;
            state.anim = mob.anim();
            state.swing = state.swingAnimation;
            state.headless = mob.headless();
            state.flailing = state.headless && mob.isAggressive();
            state.extra = mob.extra();
            if (mob.kind == MobKind.JUGGERNAUT && state.extra == 1) state.hasRedOverlay = true;
            var viewer = net.minecraft.client.Minecraft.getInstance().player;
            if (viewer != null) {
                double yaw = Math.atan2(-(viewer.getX() - mob.getX()), viewer.getZ() - mob.getZ());
                state.bubbleYaw = (float) yaw - state.bodyRot * Mth.DEG_TO_RAD;
            }
            state.animTime = mob.animTicks + partialTick;
            state.prevAnim = mob.prevAnim;
            state.prevAnimTime = mob.prevAnimTicks + mob.animTicks + partialTick;
            // Hundir explodes into light instead of tipping over
            if (mob.kind == MobKind.HUNDIR || mob.kind == MobKind.INFERNOS) state.deathTime = 0;
        }

        @Override
        public Identifier getTextureLocation(MobState state) {
            if (state.kind == MobKind.HUNDIR && state.extra == 2) return id("textures/entity/hundir_ghost.png");
            // phase 2 of Nightmare: only the eyes stay
            if (state.kind == MobKind.NIGHTMARE && state.extra == Nightmare.HIDDEN) return id("textures/entity/blank.png");
            if (state.anim == Anim.DORMANT || state.anim == Anim.WAKING && state.animTime < Hundir.RISE_AT) {
                return id("textures/entity/hundir_dormant.png");
            }
            if (state.kind == MobKind.ASSASSIN && state.extra == 1) return id("textures/entity/assassin_visible.png");
            if (state.anim == Anim.FUME) return id("textures/entity/skeletal_warrior_angry.png");
            return texture;
        }

        @Override
        protected void scale(MobState state, PoseStack poseStack) {
            poseStack.scale(size, size, size);
        }
    }
}
