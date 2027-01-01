package com.eternalcraft;

import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.network.protocol.game.ClientboundStopSoundPacket;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;

public class EternalMob extends Monster {
    public final MobKind kind;
    private int fuse;
    /** Nightmare: his opponents and missiles (server). */
    Nightmare.State nightmare;
    /** Spells and projectiles of Infernos (server). */
    Infernos.State infernos;

    /** Current animation (Anim), synced so the client can pose the model. */
    private static final EntityDataAccessor<Integer> ANIM =
        SynchedEntityData.defineId(EternalMob.class, EntityDataSerializers.INT);
    /** Level of this mob (0 until it is set). */
    private static final EntityDataAccessor<Integer> HEADLESS =
        SynchedEntityData.defineId(EternalMob.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> MOB_LEVEL =
        SynchedEntityData.defineId(EternalMob.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> EXTRA =
        SynchedEntityData.defineId(EternalMob.class, EntityDataSerializers.INT);
    /** Ticks since the current animation started (counted on both sides). */
    int animTicks;
    /** Client: the pose he is coming from, to blend into the new one. */
    int prevAnim, prevAnimTicks;
    private int lastAnim;
    /** Set while a boss walks to the spot of its next attack. */
    boolean repositioning;

    public EternalMob(EntityType<? extends EternalMob> type, Level level, MobKind kind) {
        super(type, level);
        this.kind = kind;
        // target goals depend on the kind, which is not set yet inside registerGoals()
        if (!level.isClientSide()) {
            // the Titan and the Colossus are neutral: they only fight back
            if (kind != MobKind.TITAN && kind != MobKind.COLOSSUS) targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
            if (kind == MobKind.JUGGERNAUT) {
                targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, net.minecraft.world.entity.Mob.class, true));
            }
        }
    }

    /** Skeletal Warrior spin: length of the current one and when the next may start. */
    int spinTicks, spinReady;
    /** The other skeleton in a social moment. */
    EternalMob buddy;
    /** When this warrior may socialize again. */
    int socialReady;
    /** Leader: when it may knight again. Warrior: the leader it is walking to, and for how long. */
    int knightReady, knightWalk;
    EternalMob knighting;
    /** True while the spin is only a show for friends (no damage). */
    boolean showSpin;
    /** Center of the headless run. */
    net.minecraft.world.phys.Vec3 panicCenter;
    /** When the next special ability may start. */
    int abilityReady;
    /** Direction of the Decaying Giant's beam. */
    net.minecraft.world.phys.Vec3 beamAim;
    /** When the Nether Hound may breathe fire again. */
    int fireReady;

    private void equip(net.minecraft.world.entity.EquipmentSlot slot, ItemStack stack) {
        if (getItemBySlot(slot).isEmpty()) setItemSlot(slot, stack);
        setDropChance(slot, 0.0F);
    }

    /** Crypt gear is only for looks here: its bonuses are removed so the Guardian keeps its own damage. */
    private ItemStack cryptGear(String name) {
        var item = ForgeRegistries.ITEMS.getValue(Identifier.fromNamespaceAndPath(EternalCraft.MODID, name));
        var stack = new ItemStack(item);
        stack.set(net.minecraft.core.component.DataComponents.ATTRIBUTE_MODIFIERS,
            net.minecraft.world.item.component.ItemAttributeModifiers.EMPTY);
        return stack;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(ANIM, Anim.NONE);
        builder.define(MOB_LEVEL, 0);
        builder.define(HEADLESS, 0);
        builder.define(EXTRA, 0);
    }

    int shownLevel() {
        int value = entityData.get(MOB_LEVEL);
        return value > 0 ? value : kind.mobLevel();
    }

    /** Every mod mob gains 1 level per 2 levels of the nearest player; health is handled by Scaling. */
    void applyLevel() {
        var data = getPersistentData();
        int value = data.getIntOr("ec_mob_level", 0);
        if (value == 0) {
            int bonus = Scaling.apply(this, level());
            if (data.getBooleanOr("ec_scaled", false)) {
                value = kind.mobLevel() + bonus;
                data.putInt("ec_mob_level", value);
            }
        }
        entityData.set(MOB_LEVEL, value);
    }

    int extra() {
        return entityData.get(EXTRA);
    }

    void setExtra(int value) {
        entityData.set(EXTRA, value);
    }

    int anim() {
        return entityData.get(ANIM);
    }

    void setAnim(int anim) {
        entityData.set(ANIM, anim);
        lastAnim = anim;
        animTicks = 0;
    }

    /** True while a special animation controls the mob. */
    boolean busy() {
        // Infernos keeps walking while he throws fireballs
        return kind == MobKind.HUNDIR || repositioning || anim() != Anim.NONE && anim() != Anim.SPIN
            && anim() != Anim.INF_FIREBALL;
    }

    @Override
    public void tick() {
        super.tick();
        if (anim() != lastAnim) {
            prevAnim = lastAnim;
            prevAnimTicks = animTicks;
            lastAnim = anim();
            animTicks = 0;
        } else {
            animTicks++;
        }
    }

    static AttributeSupplier attributes(MobKind kind) {
        return Monster.createMonsterAttributes()
            .add(Attributes.MAX_HEALTH, Math.min(kind.health, 1024))
            .add(Attributes.FOLLOW_RANGE, kind.isBoss()
                || kind == MobKind.SKELETAL_WARRIOR || kind == MobKind.SKELETAL_LEADER ? 40.0 : 16.0)
            .add(Attributes.ATTACK_DAMAGE, kind == MobKind.NIGHTMARE_GHOST ? 0.5 : kind.damage)
            .add(Attributes.MOVEMENT_SPEED, kind.speed)
            .build();
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.0, false) {
            @Override
            public boolean canUse() {
                return !busy() && super.canUse();
            }

            @Override
            public boolean canContinueToUse() {
                return !busy() && super.canContinueToUse();
            }
        });
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 1.0) {
            @Override
            public boolean canUse() {
                return !busy() && super.canUse();
            }

            @Override
            public boolean canContinueToUse() {
                return !busy() && super.canContinueToUse();
            }
        });
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8.0F));
        goalSelector.addGoal(6, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide() || !isAlive()) return;
        // Leviathan and Spirit Walker are disabled: any that exists or is summoned disappears
        if (kind == MobKind.LEVIATHAN || kind == MobKind.SPIRIT_WALKER) {
            discard();
            return;
        }
        if (Nightmare.orphan(this)) {
            discard();
            return;
        }
        if (tickCount == 1) applyLevel();
        // also updates the ones saved by older versions
        if (tickCount == 1 && (kind == MobKind.DECAYING_GIANT || kind == MobKind.ICE_ELEMENTAL)) {
            getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(kind.damage);
        }
        if (tickCount == 1 && getPersistentData().getBooleanOr("ec_headless", false)) entityData.set(HEADLESS, 1);
        if (skeleton() && level() instanceof ServerLevel server && getPersistentData().getBooleanOr("ec_pack", false)) {
            spawnPack(server);
        }
        if (tickCount == 1 && kind == MobKind.SKELETAL_LEADER) {
            // the sword is for looks: its bonus is removed so the leader keeps its own damage
            equip(net.minecraft.world.entity.EquipmentSlot.MAINHAND, cryptGear("crypt_sword"));
        }
        if (tickCount == 1 && kind == MobKind.FEL_GUARD) {
            equip(net.minecraft.world.entity.EquipmentSlot.MAINHAND, cryptGear("fatality"));
        }
        if (tickCount == 1 && anim() == Anim.NONE && hasCustomName() && getCustomName().getString().equals("67")) {
            setCustomName(null);
            setCustomNameVisible(false);
        }
        if (tickCount == 1 && kind == MobKind.SKELETAL_WARRIOR) {
            // the sword is only for looks: without its bonus the warrior hits for its base damage
            var sword = new ItemStack(net.minecraft.world.item.Items.IRON_SWORD);
            sword.set(net.minecraft.core.component.DataComponents.ATTRIBUTE_MODIFIERS,
                net.minecraft.world.item.component.ItemAttributeModifiers.EMPTY);
            setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND, sword);
            setDropChance(net.minecraft.world.entity.EquipmentSlot.MAINHAND, 0.0F);
            // also updates warriors saved by older versions
            getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(kind.damage);
        }
        if (tickCount == 1 && kind == MobKind.REAPER) {
            // also slows down the ones saved by older versions
            getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(kind.speed);
            // 50% more damage, counted on top of the scythe's bonus
            var damage = getAttribute(Attributes.ATTACK_DAMAGE);
            var fury = Identifier.fromNamespaceAndPath(EternalCraft.MODID, "reaper_damage");
            damage.removeModifier(fury);
            if (!Nightmare.summonedByHim(this)) damage.addTransientModifier(new net.minecraft.world.entity.ai.attributes.AttributeModifier(fury, 0.5,
                net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
            equip(net.minecraft.world.entity.EquipmentSlot.MAINHAND, cryptGear("life_reaper"));
        }
        if (tickCount == 1 && kind == MobKind.INFERNOS) {
            equip(net.minecraft.world.entity.EquipmentSlot.MAINHAND, cryptGear("inferno_sword"));
        }
        if (tickCount == 1 && kind == MobKind.CRYPT_GUARDIAN) {
            equip(net.minecraft.world.entity.EquipmentSlot.MAINHAND, cryptGear("crypt_sword"));
            equip(net.minecraft.world.entity.EquipmentSlot.HEAD, cryptGear("crypt_helmet"));
            equip(net.minecraft.world.entity.EquipmentSlot.FEET, cryptGear("crypt_boots"));
        }
        if (tickCount == 1 && (kind == MobKind.JUGGERNAUT || heavy())) {
            getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(1.0);
            getAttribute(Attributes.EXPLOSION_KNOCKBACK_RESISTANCE).setBaseValue(1.0);
        }
        // remove the name tags that older versions saved on the mob
        if (tickCount == 1 && hasCustomName() && getCustomName().getString().startsWith("Nv.")) {
            setCustomName(null);
            setCustomNameVisible(false);
        }
        var target = getTarget();
        // the Hundir's song starts as soon as the Life Essence wakes him
        if (kind.isBoss() && awake()) {
            music(kind == MobKind.HUNDIR && anim() == Anim.WAKING ? level().getNearestPlayer(this, 32.0) : target);
        }
        if (Nightmare.summonedByHim(this)) xpReward = 0;
        if (kind == MobKind.HUNDIR && !Hundir.tick(this)) return;
        if (kind == MobKind.ICE_ELEMENTAL && summoned()) {
            xpReward = 0;
            if (tickCount > 600) {
                discard(); // Hundir's elementals melt after 30 s
                return;
            }
        }
        if (kind.isBoss()) bossTick(target);
        if (kind == MobKind.JUGGERNAUT) heat();
        if (skeleton()) sunburn();
        if (kind == MobKind.ASSASSIN) stealth(target);
        if (kind == MobKind.ICE_ELEMENTAL) Abilities.iceElemental(this, target);
        if (kind == MobKind.CRYPT_GUARDIAN) Abilities.cryptGuardian(this, target);
        if (kind == MobKind.COLOSSUS) Colossus.tick(this, target);
        if (kind == MobKind.WRAITH) Abilities.wraith(this, target);
        if (kind == MobKind.TITAN) BossAttacks.titan(this, target);
        if (kind == MobKind.INFERNOS) Infernos.tick(this);
        if (kind == MobKind.NIGHTMARE) Nightmare.tick(this);
        if (kind == MobKind.DECAYING_GIANT) BossAttacks.giant(this, target);
        if (kind == MobKind.NETHER_HOUND) BossAttacks.hound(this, target);
        if (kind == MobKind.SKELETAL_WARRIOR) BossAttacks.warrior(this, target);
        if (kind == MobKind.SKELETAL_LEADER) BossAttacks.leader(this);
        if (kind == MobKind.NIGHTMARE_GHOST) {
            // glows for 5 s every minute
            if (tickCount % 1200 == 0) addEffect(new net.minecraft.world.effect.MobEffectInstance(
                net.minecraft.world.effect.MobEffects.GLOWING, 100, 0, false, false));
            if (tickCount % 5 == 0) Arcane.particles(this, "minecraft:large_smoke", 3);
            if (target != null && tickCount % 50 == 0 && distanceTo(target) > 4.0F && distanceTo(target) < 24.0F) {
                blinkDash(target);
            }
        }
        if (kind == MobKind.STONE_CREEPER) {
            if (summoned()) xpReward = 0;
            fuse = target != null && distanceTo(target) < 3.0F ? fuse + 1 : 0;
            if (fuse >= 30) {
                // the Titan's summons are weaker and never break blocks
                if (summoned()) level().explode(this, getX(), getY(), getZ(), 1.6F, Level.ExplosionInteraction.NONE);
                else level().explode(this, getX(), getY(), getZ(), 3.0F, Level.ExplosionInteraction.MOB);
                discard();
            }
        }
    }

    /** Skeletal Warriors and Leaders catch fire under the open sky by day. */
    private void sunburn() {
        if (tickCount % 20 == 0 && level() instanceof ServerLevel server && server.getSkyDarken() < 4
                && server.dimension() == Level.OVERWORLD && !isInWaterOrRain()
                && server.canSeeSky(net.minecraft.core.BlockPos.containing(getEyePosition()))) {
            igniteForSeconds(8);
        }
    }

    private int revealed;

    /** The Assassin shows itself to attack and hides again 2 s after the player gets away. */
    private void stealth(LivingEntity target) {
        if (!(level() instanceof ServerLevel server)) return;
        if (target != null && target.isAlive() && distanceTo(target) < 3.5F && hasLineOfSight(target)) revealed = 40;
        else if (revealed > 0) revealed--;
        int visible = revealed > 0 ? 1 : 0;
        if (visible == extra()) return;
        setExtra(visible); // the client swaps the texture
        if (visible == 1) {
            server.sendParticles(net.minecraft.core.particles.ParticleTypes.POOF,
                getX(), getY() + 1.0, getZ(), 30, 0.3, 0.6, 0.3, 0.03);
        }
    }

    /** Every 12 s the Juggernaut hisses like a fire going out for 3 s, smoking only during that time. */
    private void heat() {
        if (!(level() instanceof ServerLevel server)) return;
        int time = Math.floorMod(tickCount + getId() * 37, 240);
        setExtra(time < 60 ? 1 : 0); // the client paints it red
        if (time >= 60) return;
        if (time % 15 == 0) playSound(SoundEvents.FIRE_EXTINGUISH, 1.0F, 0.8F);
        if (time % 4 == 0) {
            server.sendParticles(net.minecraft.core.particles.ParticleTypes.LARGE_SMOKE,
                getX(), getY() + getBbHeight() * 0.6, getZ(), 4, 0.3, 0.5, 0.3, 0.01);
        }
    }

    private void bossTick(LivingEntity target) {
        // his reapers fight like common ones, without the spell
        if (!Nightmare.summonedByHim(this)) Extras.spells(this, target, tickCount);
    }

    private int musicTicks;

    /** Bosses that nothing can push around. */
    boolean heavy() {
        return kind == MobKind.TITAN || kind == MobKind.COLOSSUS || kind == MobKind.INFERNOS || kind == MobKind.HUNDIR;
    }

    boolean headless() {
        return entityData.get(HEADLESS) == 1;
    }

    /** A Skeletal Warrior without its skull: it lives and fights as before. */
    void loseHead() {
        entityData.set(HEADLESS, 1);
        getPersistentData().putBoolean("ec_headless", true);
        burstSkull();
    }

    private void burstSkull() {
        if (!(level() instanceof ServerLevel server)) return;
        server.sendParticles(new net.minecraft.core.particles.BlockParticleOption(
            net.minecraft.core.particles.ParticleTypes.BLOCK,
            net.minecraft.world.level.block.Blocks.BONE_BLOCK.defaultBlockState()),
            getX(), getY() + 1.7, getZ(), 60, 0.2, 0.2, 0.2, 0.15);
        server.sendParticles(net.minecraft.core.particles.ParticleTypes.POOF,
            getX(), getY() + 1.7, getZ(), 12, 0.1, 0.1, 0.1, 0.08);
        playSound(SoundEvents.SKELETON_STEP, 2.0F, 0.6F);
    }

    boolean skeleton() {
        return kind == MobKind.SKELETAL_WARRIOR || kind == MobKind.SKELETAL_LEADER;
    }

    /** A leader born in the world brings its pack on its first tick. */
    @Override
    public net.minecraft.world.entity.SpawnGroupData finalizeSpawn(net.minecraft.world.level.ServerLevelAccessor world,
            net.minecraft.world.DifficultyInstance difficulty, net.minecraft.world.entity.EntitySpawnReason reason,
            net.minecraft.world.entity.SpawnGroupData group) {
        if (kind == MobKind.SKELETAL_LEADER && (reason == net.minecraft.world.entity.EntitySpawnReason.NATURAL
                || reason == net.minecraft.world.entity.EntitySpawnReason.CHUNK_GENERATION)) {
            getPersistentData().putBoolean("ec_pack", true);
        }
        return super.finalizeSpawn(world, difficulty, reason, group);
    }

    private void spawnPack(ServerLevel server) {
        getPersistentData().putBoolean("ec_pack", false);
        int count = 3 + random.nextInt(2);
        boolean cave = !server.canSeeSky(blockPosition());
        for (int i = 0; i < count; i++) {
            var spot = packSpot(server, cave);
            ModMobs.TYPES.get(MobKind.SKELETAL_WARRIOR).get()
                .spawn(server, spot, net.minecraft.world.entity.EntitySpawnReason.MOB_SUMMONED);
        }
        // underground, the pack sometimes brings a Nightmare Ghost
        if (cave && random.nextInt(100) < 30) {
            ModMobs.TYPES.get(MobKind.NIGHTMARE_GHOST).get()
                .spawn(server, packSpot(server, true), net.minecraft.world.entity.EntitySpawnReason.MOB_SUMMONED);
        }
    }

    /** A spot next to the leader: on the surface, or on the floor of its cave. */
    private net.minecraft.core.BlockPos packSpot(ServerLevel server, boolean cave) {
        var near = blockPosition().offset(random.nextInt(7) - 3, 0, random.nextInt(7) - 3);
        if (!cave) return server.getHeightmapPos(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, near);
        for (int y = 2; y >= -3; y--) {
            var pos = near.above(y);
            if (server.getBlockState(pos.below()).isSolidRender() && server.getBlockState(pos).isAir()
                    && server.getBlockState(pos.above()).isAir()) return pos;
        }
        return blockPosition();
    }

    boolean summoned() {
        return getPersistentData().getBooleanOr("ec_summoned", false);
    }

    boolean ghost() {
        return getPersistentData().getBooleanOr("ec_ghost", false);
    }

    /** No items or loot from summoned elementals. Both forms of the vanilla method are covered. */
    protected boolean shouldDropLoot(ServerLevel level) {
        return !(kind == MobKind.ICE_ELEMENTAL && summoned() || getPersistentData().getBooleanOr("ec_infernal", false) || Nightmare.summonedByHim(this));
    }

    protected boolean shouldDropLoot() {
        return !(kind == MobKind.ICE_ELEMENTAL && summoned() || getPersistentData().getBooleanOr("ec_infernal", false) || Nightmare.summonedByHim(this));
    }

    @Override
    public int getAmbientSoundInterval() {
        return kind == MobKind.HUNDIR ? 160 : super.getAmbientSoundInterval();
    }

    boolean awake() {
        return kind != MobKind.HUNDIR || getPersistentData().getBooleanOr("ec_awake", false);
    }

    /** A Life Essence wakes the dormant Hundir. */
    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (kind == MobKind.HUNDIR && anim() == Anim.DORMANT && extra() != 2 && Extras.idOf(stack).equals("life_essence")) {
            if (!level().isClientSide()) {
                if (!player.isCreative()) {
                    stack.shrink(1);
                    // the used-up unit takes its use counter with it
                    if (!stack.isEmpty()) stack.remove(net.minecraft.core.component.DataComponents.CUSTOM_DATA);
                }
                Hundir.wake(this);
            }
            return InteractionResult.SUCCESS;
        }
        return super.mobInteract(player, hand);
    }

    @Override
    public boolean doHurtTarget(ServerLevel level, Entity target) {
        // the spin does its own damage
        if (kind == MobKind.SKELETAL_WARRIOR && anim() == Anim.SPIN) return false;
        boolean hit = super.doHurtTarget(level, target);
        if (hit && kind == MobKind.NIGHTMARE && target instanceof net.minecraft.server.level.ServerPlayer victim) {
            Nightmare.onHit(this, victim);
        }
        if (hit && kind == MobKind.GHOUL && target instanceof LivingEntity victim) {
            victim.addEffect(new MobEffectInstance(MobEffects.POISON, 100, 0));
        }
        if (hit && kind == MobKind.ICE_ELEMENTAL && target instanceof LivingEntity victim) {
            victim.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 80, 1));
        }
        // the Nightmare Ghost strikes once: darkens the view, leaves its things and vanishes
        if (hit && kind == MobKind.NIGHTMARE_GHOST && target instanceof net.minecraft.server.level.ServerPlayer victim) {
            victim.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 400, 0)); // 20 s
            Progression.award(victim, "haunted");
            drop(level, "nightmare_necklace", 1);
            drop(level, "nightmare_spawner", 1);
            level.sendParticles(net.minecraft.core.particles.ParticleTypes.LARGE_SMOKE,
                getX(), getY() + 1, getZ(), 30, 0.4, 0.6, 0.4, 0.02);
            level.playSound(null, victim.blockPosition(), ModMobs.sound("nightmare_ghost.hit", SoundEvents.ENDERMAN_TELEPORT),
                net.minecraft.sounds.SoundSource.HOSTILE, 1.0F, 1.0F);
            discard();
        }
        return hit;
    }

    /** Short teleport toward the target, up to 6 blocks, leaving a trail of smoke. */
    private void blinkDash(LivingEntity target) {
        if (!(level() instanceof ServerLevel server)) return;
        var from = position();
        var way = target.position().subtract(from);
        var step = way.normalize();
        // stops 1.5 blocks short, or earlier if there is no room there
        for (double length = Math.min(6.0, way.length() - 1.5); length >= 2.0; length -= 1.0) {
            var move = step.scale(length);
            if (!server.noCollision(this, getBoundingBox().move(move))) continue;
            for (double d = 0.0; d < length; d += 0.5) {
                var point = from.add(step.scale(d));
                server.sendParticles(net.minecraft.core.particles.ParticleTypes.LARGE_SMOKE,
                    point.x, point.y + 1.0, point.z, 3, 0.15, 0.3, 0.15, 0.01);
            }
            teleportTo(from.x + move.x, from.y + move.y, from.z + move.z);
            playSound(ModMobs.sound("nightmare_ghost.dash", SoundEvents.ENDERMAN_TELEPORT), 1.0F, 1.0F);
            return;
        }
    }

    @Override
    public boolean isPushable() {
        return anim() != Anim.DORMANT && super.isPushable();
    }

    @Override
    protected void tickDeath() {
        // the warrior's skull bursts (the model hides the head)
        if (kind == MobKind.SKELETAL_WARRIOR && deathTime == 0 && !headless()) burstSkull();
        if (kind == MobKind.INFERNOS && level() instanceof ServerLevel server) Infernos.death(this, server, deathTime + 1);
        if (kind != MobKind.HUNDIR) {
            super.tickDeath();
            return;
        }
        deathTime++;
        if (level() instanceof ServerLevel server) {
            if (anim() != Anim.DYING) setAnim(Anim.DYING);
            Hundir.death(this, server, deathTime);
            if (deathTime >= Hundir.DEATH_TICKS) remove(RemovalReason.KILLED);
        }
    }

    /** The song jumps straight to its ending, which fades out. */
    void finaleMusic() {
        if (musicTicks <= 0 || !(level() instanceof ServerLevel server)) return;
        var stop = new ClientboundStopSoundPacket(
            Identifier.fromNamespaceAndPath(EternalCraft.MODID, "music." + kind.id), SoundSource.RECORDS);
        server.players().forEach(player -> player.connection.send(stop));
        level().playSound(null, this, ModMobs.sound("music.hundir_end", null), SoundSource.RECORDS, 4.0F, 1.0F);
        musicTicks = 1_000_000; // never restarts
    }

    private void music(LivingEntity target) {
        if (musicTicks > 0) musicTicks--;
        int length = switch (kind) {
            case TITAN -> 3260;
            case NIGHTMARE -> 4098;
            case COLOSSUS -> 2887;
            case INFERNOS -> 2553;
            case HUNDIR -> 3319;
            default -> 0;
        };
        if (length == 0 || musicTicks > 0 || !(target instanceof Player)) return;
        // with more than one boss around, only one song plays
        if (!level().getEntitiesOfClass(EternalMob.class, getBoundingBox().inflate(64.0),
                m -> m != this && m.isAlive() && m.kind.isBoss() && m.musicTicks > 0).isEmpty()) return;
        musicTicks = length;
        level().playSound(null, this, ModMobs.sound("music." + kind.id, null), SoundSource.RECORDS, 4.0F, 1.0F);
    }

    @Override
    public void remove(RemovalReason reason) {
        if (kind == MobKind.HUNDIR && reason.shouldDestroy() && level() instanceof ServerLevel server) {
            Hundir.cleanup(this, server);
        }
        if (kind == MobKind.COLOSSUS && reason == RemovalReason.KILLED && level() instanceof ServerLevel server) {
            Colossus.cleanup(this, server);
        }
        if (kind == MobKind.INFERNOS && level() instanceof ServerLevel server) {
            Infernos.cleanup(this, server, reason == RemovalReason.KILLED);
        }
        if (kind == MobKind.NIGHTMARE && reason.shouldDestroy() && level() instanceof ServerLevel server) {
            if (reason == RemovalReason.KILLED) Nightmare.death(this, server);
            Nightmare.removeAdds(this, server);
        }
        if (musicTicks > 0 && level() instanceof ServerLevel server) {
            var stop = new ClientboundStopSoundPacket(
                Identifier.fromNamespaceAndPath(EternalCraft.MODID, "music." + kind.id), SoundSource.RECORDS);
            server.players().forEach(player -> player.connection.send(stop));
        }
        super.remove(reason);
    }

    /** The Colossus never despawns, not even when the world is set to Peaceful. */
    @Override
    public void checkDespawn() {
        // the Hundir stays too: dormant, fighting or as a ghost
        if (kind != MobKind.COLOSSUS && kind != MobKind.HUNDIR) super.checkDespawn();
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return !kind.isBoss() && super.removeWhenFarAway(distance);
    }

    /** Infernos cannot be taken below the health of his last stand before he has made it. */
    @Override
    public void setHealth(float health) {
        if (kind == MobKind.INFERNOS && !level().isClientSide() && !getPersistentData().getBooleanOr("ec_final", false)) {
            health = Math.max(health, Infernos.lastStand(this));
        }
        super.setHealth(health);
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        boolean forced = source.is(DamageTypeTags.BYPASSES_INVULNERABILITY);
        // his guards are not hurt by his blasts, so they never turn on him
        if (!forced && getPersistentData().getBooleanOr("ec_infernal", false)
                && source.getEntity() instanceof EternalMob master && master.kind == MobKind.INFERNOS) return false;
        int anim = anim();
        if (!forced && kind == MobKind.HUNDIR
                && (!awake() || anim == Anim.WAKING || anim == Anim.ENRAGE || ghost())) return false;
        if (!forced && anim == Anim.RISE) return false;
        if (!forced && kind == MobKind.INFERNOS) {
            // untouchable while he calls the meteors; his own blasts never count
            if (anim == Anim.INF_RAGE || anim == Anim.INF_DOOM || source.getEntity() == this) return false;
        }
        // /kill still works on Infernos
        if (forced && kind == MobKind.INFERNOS) getPersistentData().putBoolean("ec_final", true);
        if (kind.isBoss() && source.is(DamageTypeTags.IS_FALL)) return false;
        // the Titan takes 35% less damage while he calls the meteors
        if (!forced && kind == MobKind.TITAN && anim == Anim.ARMS_OPEN && extra() == 1) amount *= 0.65F;
        if (!forced && kind == MobKind.NIGHTMARE) {
            amount = Nightmare.limit(this, source.getEntity(), amount);
            if (amount <= 0.0F) return false;
        }
        boolean hurt = super.hurtServer(level, source, amount * kind.damageFactor());
        // hitting one skeleton sets every skeleton nearby on the attacker
        if (hurt && skeleton() && source.getEntity() instanceof Player player && !player.isCreative()) {
            for (EternalMob other : level.getEntitiesOfClass(EternalMob.class, getBoundingBox().inflate(48.0),
                    m -> m.skeleton() && m.isAlive())) {
                other.setTarget(player);
            }
        }
        return hurt;
    }

    @Override
    protected void dropCustomDeathLoot(ServerLevel level, DamageSource source, boolean killedByPlayer) {
        super.dropCustomDeathLoot(level, source, killedByPlayer);
        if (ghost() || kind == MobKind.ICE_ELEMENTAL && summoned()) return;
        if (getPersistentData().getBooleanOr("ec_infernal", false) || Nightmare.summonedByHim(this)) return;
        String piece = Extras.armorDrop(kind, random.nextInt(4));
        if (kind == MobKind.JUGGERNAUT) {
            // always exactly one of: chestplate, leggings or War Hammer
            int roll = random.nextInt(3);
            drop(level, roll == 2 ? "war_hammer" : Extras.armorDrop(kind, roll), 1);
        } else if (kind == MobKind.CRYPT_GUARDIAN) {
            // 20% chance of one item of the Crypt set
            if (random.nextInt(5) == 0) {
                drop(level, new String[]{"crypt_helmet", "crypt_boots", "crypt_sword"}[random.nextInt(3)], 1);
            }
        } else if (piece != null && kind != MobKind.INFERNOS && kind != MobKind.NIGHTMARE && (kind.isBoss() || random.nextInt(20) == 0)) {
            drop(level, piece, 1);
        }
        if (random.nextInt(20) == 0) drop(level, "life_essence", 1);
        switch (kind) {
            case TITAN -> { dropTempleMap(level, source); drop(level, "titan_soul", 1); spawnAtLocation(level, new ItemStack(net.minecraft.world.item.Items.EMERALD, 2)); rare(level, "force_sword", 4); }
            case NIGHTMARE -> {
                spawnAtLocation(level, new ItemStack(net.minecraft.world.item.Items.EMERALD, 3));
                rare(level, "rune", 3);
                drop(level, new String[]{"nightmare_helmet", "nightmare_chestplate", "nightmare_leggings",
                    "nightmare_boots", "nightmare_sword"}[random.nextInt(5)], 1);
            }
            case COLOSSUS -> { drop(level, "essence_of_colossus", 1); spawnAtLocation(level, new ItemStack(net.minecraft.world.item.Items.EMERALD, 3)); rare(level, "colossus_sword", 4); }
            case HUNDIR -> { drop(level, "life_essence", 1); drop(level, "titan_soul", 1); rare(level, "permafrost_sword", 4); }
            case INFERNOS -> {
                spawnAtLocation(level, new ItemStack(net.minecraft.world.item.Items.EMERALD, 3));
                drop(level, "rune", 1);
                // exactly one piece of his gear
                drop(level, new String[]{"inferno_sword", "inferno_helmet", "inferno_chestplate", "inferno_leggings",
                    "inferno_boots", "inferno_bow"}[random.nextInt(6)], 1);
            }
            case LEVIATHAN -> rare(level, "fatality", 18);
            case NIGHTMARE_GHOST -> { drop(level, "nightmare_necklace", 1); drop(level, "nightmare_spawner", 1); }
            case REAPER -> rare(level, "life_reaper", 4);
            case SPIRIT_WALKER -> rare(level, "plague_sword", 17);
            case DECAYING_GIANT -> {
                if (random.nextInt(100) < 25) drop(level, "plague_sword", 1);
                if (random.nextInt(100) < 30) drop(level, "living_plate", 1);
                if (random.nextInt(100) < 5) drop(level, "rune_stamina", 1);
            }
            case GHOUL -> {
                rare(level, "regeneration_plate", 10);
                rare(level, "plague_sword", 20);
            }
            case WRAITH -> rare(level, "rune_slow_fall", 20);
            case SKELETAL_WARRIOR -> {
                rare(level, "rune_thorn", 30);
                int bones = random.nextInt(3);
                if (bones > 0) spawnAtLocation(level, new ItemStack(net.minecraft.world.item.Items.BONE, bones));
                if (random.nextInt(100) < 15) spawnAtLocation(level, new ItemStack(net.minecraft.world.item.Items.IRON_SWORD));
            }
            case SKELETAL_LEADER -> {
                rare(level, "crypt_sword", 20); // 5%
                spawnAtLocation(level, new ItemStack(net.minecraft.world.item.Items.BONE, 2 + random.nextInt(2)));
            }
            default -> { }
        }
    }

    /** A map to the nearest Colossus temple (they only exist in the Overworld). */
    private void dropTempleMap(ServerLevel level, DamageSource source) {
        var killer = source.getEntity() instanceof net.minecraft.server.level.ServerPlayer player ? player
            : level.getNearestPlayer(this, 64.0) instanceof net.minecraft.server.level.ServerPlayer near ? near : null;
        boolean known = killer != null && Progression.earned(killer, "kill_colossus");
        ServerLevel overworld = level.getServer().overworld();
        net.minecraft.core.BlockPos temple = Ruins.findColossus(overworld, blockPosition());
        if (temple == null) return;
        var id = overworld.getFreeMapId();
        overworld.setMapData(id, net.minecraft.world.level.saveddata.maps.MapItemSavedData.createFresh(
            temple.getX(), temple.getZ(), (byte) 2, true, true, net.minecraft.world.level.Level.OVERWORLD));
        var map = new ItemStack(net.minecraft.world.item.Items.FILLED_MAP);
        map.set(net.minecraft.core.component.DataComponents.MAP_ID, id);
        map.set(net.minecraft.core.component.DataComponents.ITEM_NAME,
            net.minecraft.network.chat.Component.literal(known ? "Colossus Temple Map" : "???"));
        net.minecraft.world.item.MapItem.renderBiomePreviewMap(overworld, map);
        net.minecraft.world.level.saveddata.maps.MapItemSavedData.addTargetDecoration(map, temple, "+",
            net.minecraft.world.level.saveddata.maps.MapDecorationTypes.RED_X);
        spawnAtLocation(level, map);
    }

    private void rare(ServerLevel level, String name, int chance) {
        if (random.nextInt(chance) == 0) drop(level, name, 1);
    }

    private void drop(ServerLevel level, String name, int count) {
        var item = ForgeRegistries.ITEMS.getValue(Identifier.fromNamespaceAndPath(EternalCraft.MODID, name));
        if (item != null) spawnAtLocation(level, new ItemStack(item, count));
    }

    @Override
    protected SoundEvent getAmbientSound() {
        // Hundir only mutters while awake and between abilities
        if (kind == MobKind.HUNDIR && (!awake() || anim() != Anim.NONE)) return null;
        return ModMobs.sound(kind.id + ".ambient", null);
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        if (kind == MobKind.CRYPT_GUARDIAN) return SoundEvents.SKELETON_HURT;
        return ModMobs.sound(kind.id + ".hurt", super.getHurtSound(source));
    }

    @Override
    protected SoundEvent getDeathSound() {
        if (kind == MobKind.CRYPT_GUARDIAN) return SoundEvents.SKELETON_DEATH;
        if (kind == MobKind.HUNDIR) return null; // played louder by Hundir.death
        return ModMobs.sound(kind.id + ".death", super.getDeathSound());
    }

    @Override
    protected float getSoundVolume() {
        return kind == MobKind.INFERNOS ? 4.0F : kind == MobKind.NIGHTMARE ? 2.0F : super.getSoundVolume();
    }

    @Override
    public float getVoicePitch() {
        // a lower pitch also plays the sound slower
        return kind == MobKind.CRYPT_GUARDIAN ? super.getVoicePitch() * 0.7F : super.getVoicePitch();
    }
}
