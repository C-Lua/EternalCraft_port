package com.eternalcraft;

public enum MobKind {
    ASSASSIN("assassin", 12, 8, 0.25F, 1.0F, new String[]{"head", "body", "rightarm", "leftarm", "rightleg", "leftleg"}),
    GHOUL("ghoul", 14, 4, 0.31F, 1.0F, new String[]{"head", "body", "rightarm", "leftarm", "rightleg", "leftleg"}),
    STONE_CREEPER("stone_creeper", 1, 0, 0.25F, 1.0F, new String[]{"head", "body", "rightleg_back", "leftleg_back", "rightleg_front", "leftleg_front"}),
    WRAITH("wraith", 25, 6, 0.29F, 1.0F, new String[]{"head", "body", "rightarm", "leftarm", "rightleg", "leftleg"}),
    DECAYING_GIANT("decaying_giant", 85, 14, 0.24F, 2.0F, new String[]{"plagueshape", "head", "body", "rightshoulder", "leftshoulder", "rightleg", "leftleg", "leftfoot", "rightleg2", "rightfoot", "bodyup", "leftarm", "rightarm"}),
    FEL_GUARD("fel_guard", 14, 6, 0.32F, 1.0F, new String[]{"head", "body", "rightarm", "leftarm", "rightleg", "leftleg", "leftarmspike", "leftarmspike2", "leftarmspike3", "rightarmspike", "rightarmspike2", "rightarmspike3"}),
    NETHER_HOUND("nether_hound", 80, 25, 0.346F, 3.0F, new String[]{"wolfhead", "body", "mane", "leg1", "leg2", "leg3", "leg4", "tail", "nose"}),
    ICE_ELEMENTAL("ice_elemental", 30, 10, 0.31F, 1.0F, new String[]{"rightshoulder", "rightarm", "rightwristlet", "leftshoulder", "leftarm", "leftwristlet", "rightspike", "leftspike", "head", "body", "body2", "body3"}),
    SKELETAL_WARRIOR("skeletal_warrior", 22, 2, 0.3F, 1.0F, new String[]{"head", "body", "rightarm", "leftarm", "rightleg", "leftleg"}),
    SKELETAL_LEADER("skeletal_leader", 60, 12, 0.22F, 1.35F, new String[]{"head", "body", "rightarm", "leftarm", "rightleg", "leftleg"}),
    CRYPT_GUARDIAN("crypt_guardian", 50, 13, 0.25F, 2.0F, new String[]{"head", "body", "rightarm", "leftarm", "rightleg", "leftleg"}),
    TITAN("titan", 600, 10, 0.28F, 2.0F, new String[]{"head", "body", "rightarm", "leftarm", "rightleg", "leftleg", "leftarmspike", "leftarmspike2", "leftarmspike3", "rightarmspike", "rightarmspike2", "rightarmspike3"}),
    NIGHTMARE("nightmare", 430, 10, 0.33F, 1.0F, new String[]{"head", "body", "rightarm", "leftarm", "body2", "body3", "rightarmweapon1", "rightarmweapon2", "leftarmweapon1", "leftarmweapon2"}),
    JUGGERNAUT("juggernaut", 45, 16, 0.23F, 1.0F, new String[]{"rightshoulder", "leftshoulder", "head", "body", "chest", "rightarm", "leftarm", "rightleg", "leftleg"}),
    COLOSSUS("colossus", 1700, 20, 0.22F, 2.0F, new String[]{"rightshoulder", "rightarm", "leftshoulder", "leftarm", "head", "body", "chest", "rightleg", "leftleg"}),
    HUNDIR("hundir", 4000, 19, 0.26F, 3.0F, new String[]{"head", "body", "body2", "body3", "rightshoulder", "rightarm", "rightwristlet", "leftshoulder", "leftarm", "leftwristlet", "rightspike", "leftspike", "leftshard", "rightshard"}),
    INFERNOS("infernos", 1666, 15, 0.3F, 3.0F, new String[]{"head", "body", "rightarm", "leftarm", "rightleg", "leftleg", "body2", "tooth", "tooth2", "tooth3", "tooth4", "tooth5", "tooth6", "tooth7", "tooth8", "tooth9", "tooth10", "tooth11", "tooth12", "spike", "spike2", "shoulder", "shoulder2"}),
    REAPER("reaper", 30, 10, 0.12F, 1.0F, new String[]{"head", "body", "rightarm", "leftarm", "rightleg", "leftleg"}),
    LEVIATHAN("leviathan", 350, 25, 0.32F, 1.0F, new String[]{"head", "body", "rightarm", "leftarm", "rightleg", "leftleg"}),
    SPIRIT_WALKER("spirit_walker", 14, 4, 0.25F, 1.0F, new String[]{"head", "body", "rightarm", "leftarm", "rightleg", "leftleg"}),
    NIGHTMARE_GHOST("nightmare_ghost", 1, 1, 0.42F, 1.0F, new String[]{"head", "body", "rightarm", "leftarm", "body2", "body3", "rightarmweapon1", "rightarmweapon2", "leftarmweapon1", "leftarmweapon2"});

    public boolean isBoss() {
        return switch (this) {
            case TITAN, NIGHTMARE, COLOSSUS, HUNDIR, INFERNOS, LEVIATHAN -> true;
            default -> false;
        };
    }

    /** Level shown on the mob's health bar. */
    public int mobLevel() {
        return switch (this) {
            case GHOUL, SPIRIT_WALKER, STONE_CREEPER -> 4;
            case ASSASSIN -> 5;
            case SKELETAL_WARRIOR, NIGHTMARE_GHOST -> 8;
            case WRAITH, FEL_GUARD -> 10;
            case ICE_ELEMENTAL -> 13;
            case SKELETAL_LEADER -> 14;
            case CRYPT_GUARDIAN -> 16;
            case JUGGERNAUT -> 17;
            case REAPER, DECAYING_GIANT -> 18;
            case TITAN -> 20;
            case NETHER_HOUND -> 24;
            case COLOSSUS -> 25;
            case LEVIATHAN -> 28;
            case NIGHTMARE -> 30;
            case INFERNOS -> 35;
            case HUNDIR -> 40;
        };
    }

    /** The game caps health at 1024; bosses above that take less damage. */
    public float damageFactor() {
        return Math.min(1.0F, 1024.0F / health);
    }

    public final String id;
    public final int health, damage;
    public final float speed, scale;
    public final String[] parts;

    MobKind(String id, int health, int damage, float speed, float scale, String[] parts) {
        this.id = id;
        this.health = health;
        this.damage = damage;
        this.speed = speed;
        this.scale = scale;
        this.parts = parts;
    }
}
