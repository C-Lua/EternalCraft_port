package com.eternalcraft;

import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

final class EternalModels {
    static LayerDefinition assassin() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("head", CubeListBuilder.create().mirror(false).texOffs(0, 0).addBox(-4.0F, -8.0F, -4.0F, 8.0F, 8.0F, 8.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("body", CubeListBuilder.create().mirror(false).texOffs(16, 16).addBox(-4.0F, 0.0F, -2.0F, 8.0F, 12.0F, 4.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("rightarm", CubeListBuilder.create().mirror(false).texOffs(40, 16).addBox(-3.0F, -2.0F, -2.0F, 4.0F, 12.0F, 4.0F), PartPose.offsetAndRotation(-5.0F, 2.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("leftarm", CubeListBuilder.create().mirror(true).texOffs(40, 16).addBox(-1.0F, -2.0F, -2.0F, 4.0F, 12.0F, 4.0F), PartPose.offsetAndRotation(5.0F, 2.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("rightleg", CubeListBuilder.create().mirror(false).texOffs(0, 16).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 12.0F, 4.0F), PartPose.offsetAndRotation(-2.0F, 12.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("leftleg", CubeListBuilder.create().mirror(true).texOffs(0, 16).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 12.0F, 4.0F), PartPose.offsetAndRotation(2.0F, 12.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        return LayerDefinition.create(mesh, 64, 32);
    }

    static LayerDefinition ghoul() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("head", CubeListBuilder.create().mirror(false).texOffs(0, 0).addBox(-3.0F, -3.5F, -6.0F, 5.0F, 5.0F, 5.0F), PartPose.offsetAndRotation(0.0F, 5.0F, -4.0F, -0.3490659F, 0.0F, 0.0F));
        root.addOrReplaceChild("body", CubeListBuilder.create().mirror(false).texOffs(16, 16).addBox(-4.0F, -1.0F, -7.0F, 7.0F, 10.0F, 3.0F), PartPose.offsetAndRotation(0.0F, 4.0F, 0.0F, 0.4886922F, 0.0F, 0.0F));
        root.addOrReplaceChild("rightarm", CubeListBuilder.create().mirror(false).texOffs(40, 16).addBox(-3.0F, 0.0F, -2.0F, 3.0F, 10.0F, 3.0F), PartPose.offsetAndRotation(-4.0F, 7.0F, -3.0F, -0.8364155F, 0.0F, 0.0F));
        root.addOrReplaceChild("leftarm", CubeListBuilder.create().mirror(false).texOffs(40, 16).addBox(0.0F, 0.0F, -2.0F, 3.0F, 10.0F, 3.0F), PartPose.offsetAndRotation(3.0F, 7.0F, -5.0F, -1.337191F, 0.0F, 0.0F));
        root.addOrReplaceChild("rightleg", CubeListBuilder.create().mirror(false).texOffs(0, 16).addBox(-2.0F, 0.0F, -2.0F, 3.0F, 10.0F, 3.0F), PartPose.offsetAndRotation(-2.0F, 14.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("leftleg", CubeListBuilder.create().mirror(false).texOffs(0, 16).addBox(-2.0F, 0.0F, -2.0F, 3.0F, 10.0F, 3.0F), PartPose.offsetAndRotation(2.0F, 14.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        return LayerDefinition.create(mesh, 64, 32);
    }

    static LayerDefinition stone_creeper() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("head", CubeListBuilder.create().mirror(false).texOffs(0, 0).addBox(-4.0F, -8.0F, -4.0F, 8.0F, 8.0F, 8.0F), PartPose.offsetAndRotation(0.0F, 6.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("body", CubeListBuilder.create().mirror(false).texOffs(16, 16).addBox(-4.0F, 0.0F, -2.0F, 8.0F, 12.0F, 4.0F), PartPose.offsetAndRotation(0.0F, 6.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("rightleg_back", CubeListBuilder.create().mirror(false).texOffs(0, 16).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 6.0F, 4.0F), PartPose.offsetAndRotation(-2.0F, 18.0F, 4.0F, 0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("leftleg_back", CubeListBuilder.create().mirror(false).texOffs(0, 16).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 6.0F, 4.0F), PartPose.offsetAndRotation(2.0F, 18.0F, 4.0F, 0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("rightleg_front", CubeListBuilder.create().mirror(false).texOffs(0, 16).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 6.0F, 4.0F), PartPose.offsetAndRotation(-2.0F, 18.0F, -4.0F, 0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("leftleg_front", CubeListBuilder.create().mirror(false).texOffs(0, 16).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 6.0F, 4.0F), PartPose.offsetAndRotation(2.0F, 18.0F, -4.0F, 0.0F, 0.0F, 0.0F));
        return LayerDefinition.create(mesh, 64, 32);
    }

    static LayerDefinition wraith() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("head", CubeListBuilder.create().mirror(false).texOffs(0, 0).addBox(-4.0F, -8.0F, -4.0F, 8.0F, 8.0F, 8.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("body", CubeListBuilder.create().mirror(false).texOffs(16, 16).addBox(-4.0F, 0.0F, -2.0F, 8.0F, 12.0F, 4.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("rightarm", CubeListBuilder.create().mirror(false).texOffs(40, 16).addBox(-3.0F, -2.0F, -2.0F, 4.0F, 12.0F, 4.0F), PartPose.offsetAndRotation(-5.0F, 2.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("leftarm", CubeListBuilder.create().mirror(true).texOffs(40, 16).addBox(-1.0F, -2.0F, -2.0F, 4.0F, 12.0F, 4.0F), PartPose.offsetAndRotation(5.0F, 2.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("rightleg", CubeListBuilder.create().mirror(false).texOffs(0, 16).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 12.0F, 4.0F), PartPose.offsetAndRotation(-2.0F, 12.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("leftleg", CubeListBuilder.create().mirror(true).texOffs(0, 16).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 12.0F, 4.0F), PartPose.offsetAndRotation(2.0F, 12.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        return LayerDefinition.create(mesh, 64, 32);
    }

    static LayerDefinition decaying_giant() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("plagueshape", CubeListBuilder.create().mirror(false).texOffs(32, 0).addBox(-8.0F, -6.0F, -4.0F, 5.0F, 5.0F, 7.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.1047198F, 0.2557062F));
        root.addOrReplaceChild("head", CubeListBuilder.create().mirror(false).texOffs(0, 0).addBox(-5.0F, -11.0F, -5.0F, 8.0F, 8.0F, 8.0F), PartPose.offsetAndRotation(0.0F, 1.0F, 0.0F, 0.2792527F, 0.0F, 0.3316126F));
        root.addOrReplaceChild("body", CubeListBuilder.create().mirror(false).texOffs(92, 0).addBox(-8.0F, 2.0F, -3.0F, 12.0F, 9.0F, 6.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, -0.122173F));
        root.addOrReplaceChild("rightshoulder", CubeListBuilder.create().mirror(false).texOffs(0, 16).addBox(-2.0F, -3.0F, -3.0F, 4.0F, 7.0F, 6.0F), PartPose.offsetAndRotation(-7.0F, -1.0F, 0.0F, 0.0F, 0.0174533F, 0.9075712F));
        root.addOrReplaceChild("leftshoulder", CubeListBuilder.create().mirror(false).texOffs(38, 16).addBox(-3.0F, -2.0F, -3.0F, 6.0F, 7.0F, 6.0F), PartPose.offsetAndRotation(5.0F, 2.0F, 0.0F, 0.0F, -0.0174533F, -0.9424778F));
        root.addOrReplaceChild("rightleg", CubeListBuilder.create().mirror(false).texOffs(0, 34).addBox(-3.0F, -2.0F, -3.0F, 4.0F, 5.0F, 6.0F), PartPose.offsetAndRotation(-2.0F, 12.0F, 0.0F, 0.0F, 0.0174533F, -0.296706F));
        root.addOrReplaceChild("leftleg", CubeListBuilder.create().mirror(false).texOffs(66, 34).addBox(-1.0F, -2.0F, -2.0F, 4.0F, 12.0F, 4.0F), PartPose.offsetAndRotation(2.0F, 12.0F, 0.0F, 0.0F, 0.0F, -0.2443461F));
        root.addOrReplaceChild("leftfoot", CubeListBuilder.create().mirror(false).texOffs(82, 34).addBox(1.0F, 9.0F, -4.0F, 4.0F, 3.0F, 7.0F), PartPose.offsetAndRotation(2.0F, 12.0F, 0.0F, 0.0F, 0.3839724F, -0.0523599F));
        root.addOrReplaceChild("rightleg2", CubeListBuilder.create().mirror(false).texOffs(20, 34).addBox(-2.1F, 2.0F, -3.0F, 4.0F, 9.0F, 6.0F), PartPose.offsetAndRotation(-2.0F, 12.0F, 0.0F, 0.0F, 0.0F, 0.2617994F));
        root.addOrReplaceChild("rightfoot", CubeListBuilder.create().mirror(false).texOffs(40, 34).addBox(-5.0F, 9.0F, -4.5F, 5.0F, 3.0F, 8.0F), PartPose.offsetAndRotation(-2.0F, 12.0F, 0.0F, 0.0F, -0.2268928F, 0.0F));
        root.addOrReplaceChild("bodyup", CubeListBuilder.create().mirror(false).texOffs(56, 0).addBox(-7.0F, -3.0F, -3.0F, 12.0F, 8.0F, 6.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0174533F, 0.2094395F));
        root.addOrReplaceChild("leftarm", CubeListBuilder.create().mirror(false).texOffs(62, 16).addBox(2.0F, 1.0F, -2.0F, 4.0F, 14.0F, 4.0F), PartPose.offsetAndRotation(5.0F, 2.0F, 0.0F, 0.0F, 0.0F, -0.0228235F));
        root.addOrReplaceChild("rightarm", CubeListBuilder.create().mirror(false).texOffs(20, 16).addBox(-4.0F, 1.0F, -3.0F, 3.0F, 9.0F, 6.0F), PartPose.offsetAndRotation(-7.0F, -1.0F, 0.0F, 0.0F, 0.0F, 0.0896418F));
        return LayerDefinition.create(mesh, 128, 64);
    }

    static LayerDefinition fel_guard() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("head", CubeListBuilder.create().mirror(false).texOffs(0, 0).addBox(-4.0F, -8.0F, -4.0F, 8.0F, 8.0F, 8.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("body", CubeListBuilder.create().mirror(false).texOffs(16, 16).addBox(-4.0F, 0.0F, -2.0F, 8.0F, 12.0F, 4.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("rightarm", CubeListBuilder.create().mirror(false).texOffs(40, 16).addBox(-3.0F, -2.0F, -2.0F, 4.0F, 12.0F, 4.0F), PartPose.offsetAndRotation(-5.0F, 2.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("leftarm", CubeListBuilder.create().mirror(false).texOffs(40, 16).addBox(-1.0F, -2.0F, -2.0F, 4.0F, 12.0F, 4.0F), PartPose.offsetAndRotation(5.0F, 2.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("rightleg", CubeListBuilder.create().mirror(false).texOffs(0, 16).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 12.0F, 4.0F), PartPose.offsetAndRotation(-2.0F, 12.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("leftleg", CubeListBuilder.create().mirror(false).texOffs(0, 16).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 12.0F, 4.0F), PartPose.offsetAndRotation(2.0F, 12.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("leftarmspike", CubeListBuilder.create().mirror(false).texOffs(32, 0).addBox(0.0F, -3.0F, -1.0F, 1.0F, 3.0F, 2.0F), PartPose.offsetAndRotation(5.5F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("leftarmspike2", CubeListBuilder.create().mirror(false).texOffs(32, 6).addBox(-1.0F, -3.0F, -1.0F, 1.0F, 4.0F, 2.0F), PartPose.offsetAndRotation(8.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.4886922F));
        root.addOrReplaceChild("leftarmspike3", CubeListBuilder.create().mirror(false).texOffs(56, 0).addBox(-0.7F, -3.5F, -1.0F, 1.0F, 4.0F, 2.0F), PartPose.offsetAndRotation(9.0F, -3.0F, 0.0F, 0.0F, 0.0F, -0.1745329F));
        root.addOrReplaceChild("rightarmspike", CubeListBuilder.create().mirror(false).texOffs(50, 0).addBox(-1.0F, -3.0F, -1.0F, 1.0F, 3.0F, 2.0F), PartPose.offsetAndRotation(-5.5F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("rightarmspike2", CubeListBuilder.create().mirror(false).texOffs(38, 0).addBox(0.0F, -3.0F, -1.0F, 1.0F, 4.0F, 2.0F), PartPose.offsetAndRotation(-8.0F, 0.0F, 0.0F, 0.0F, 0.0F, -0.4886922F));
        root.addOrReplaceChild("rightarmspike3", CubeListBuilder.create().mirror(false).texOffs(44, 0).addBox(-0.3F, -3.5F, -1.0F, 1.0F, 4.0F, 2.0F), PartPose.offsetAndRotation(-9.0F, -3.0F, 0.0F, 0.0F, 0.0F, 0.1745329F));
        return LayerDefinition.create(mesh, 64, 32);
    }

    static LayerDefinition nether_hound() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("wolfhead", CubeListBuilder.create().mirror(false).texOffs(0, 0).addBox(-3.0F, -3.0F, -2.0F, 6.0F, 6.0F, 4.0F), PartPose.offsetAndRotation(-1.0F, 13.5F, -7.0F, 0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("body", CubeListBuilder.create().mirror(false).texOffs(18, 14).addBox(-4.0F, -2.0F, -3.0F, 6.0F, 9.0F, 6.0F), PartPose.offsetAndRotation(0.0F, 14.0F, 2.0F, 1.570796F, 0.0F, 0.0F));
        root.addOrReplaceChild("mane", CubeListBuilder.create().mirror(false).texOffs(21, 0).addBox(-4.0F, -3.0F, -3.0F, 8.0F, 6.0F, 7.0F), PartPose.offsetAndRotation(-1.0F, 14.0F, -3.0F, 1.570796F, 0.0F, 0.0F));
        root.addOrReplaceChild("leg1", CubeListBuilder.create().mirror(false).texOffs(0, 18).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 8.0F, 3.0F), PartPose.offsetAndRotation(-2.5F, 16.0F, 7.0F, 0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("leg2", CubeListBuilder.create().mirror(false).texOffs(0, 18).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 8.0F, 3.0F), PartPose.offsetAndRotation(0.5F, 16.0F, 7.0F, 0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("leg3", CubeListBuilder.create().mirror(false).texOffs(0, 18).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 8.0F, 3.0F), PartPose.offsetAndRotation(-2.5F, 16.0F, -4.0F, 0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("leg4", CubeListBuilder.create().mirror(false).texOffs(0, 18).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 8.0F, 3.0F), PartPose.offsetAndRotation(0.5F, 16.0F, -4.0F, 0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("tail", CubeListBuilder.create().mirror(false).texOffs(9, 18).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 6.0F, 2.0F), PartPose.offsetAndRotation(-1.0F, 12.0F, 8.0F, 1.731078F, 0.0F, 0.0F));
        root.addOrReplaceChild("nose", CubeListBuilder.create().mirror(false).texOffs(0, 10).addBox(-2.0F, 0.0F, -4.0F, 3.0F, 3.0F, 3.0F), PartPose.offsetAndRotation(-0.5F, 13.5F, -7.0F, 0.0F, 0.0F, 0.0F));
        return LayerDefinition.create(mesh, 64, 32);
    }

    static LayerDefinition ice_elemental() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("rightshoulder", CubeListBuilder.create().mirror(false).texOffs(0, 36).addBox(-6.0F, -4.0F, -3.0F, 7.0F, 7.0F, 6.0F), PartPose.offsetAndRotation(-9.0F, -6.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("rightarm", CubeListBuilder.create().mirror(false).texOffs(40, 17).addBox(-5.0F, 3.0F, -2.0F, 4.0F, 15.0F, 4.0F), PartPose.offsetAndRotation(-9.0F, -6.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("rightwristlet", CubeListBuilder.create().mirror(false).texOffs(26, 36).addBox(-6.0F, 8.0F, -3.0F, 6.0F, 3.0F, 6.0F), PartPose.offsetAndRotation(-9.0F, -6.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("leftshoulder", CubeListBuilder.create().mirror(false).texOffs(0, 36).addBox(1.0F, -4.0F, -3.0F, 7.0F, 7.0F, 6.0F), PartPose.offsetAndRotation(7.0F, -6.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("leftarm", CubeListBuilder.create().mirror(false).texOffs(40, 17).addBox(2.0F, 3.0F, -2.0F, 4.0F, 15.0F, 4.0F), PartPose.offsetAndRotation(8.0F, -6.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("leftwristlet", CubeListBuilder.create().mirror(false).texOffs(26, 36).addBox(1.0F, 8.0F, -3.0F, 6.0F, 3.0F, 6.0F), PartPose.offsetAndRotation(8.0F, -6.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("rightspike", CubeListBuilder.create().mirror(false).texOffs(48, 53).addBox(-3.0F, -12.0F, -2.0F, 3.0F, 7.0F, 4.0F), PartPose.offsetAndRotation(-9.0F, -6.0F, 0.0F, 0.0F, 0.0F, -0.7853982F));
        root.addOrReplaceChild("leftspike", CubeListBuilder.create().mirror(false).texOffs(48, 53).addBox(1.0F, -13.0F, -2.0F, 3.0F, 7.0F, 4.0F), PartPose.offsetAndRotation(7.0F, -6.0F, 0.0F, 0.0F, 0.0F, 0.7853982F));
        root.addOrReplaceChild("head", CubeListBuilder.create().mirror(false).texOffs(0, 0).addBox(-3.0F, -5.0F, -5.0F, 6.0F, 10.0F, 4.0F), PartPose.offsetAndRotation(0.0F, -7.0F, -1.0F, 0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("body", CubeListBuilder.create().mirror(false).texOffs(0, 15).addBox(-8.0F, -7.0F, -2.0F, 16.0F, 17.0F, 4.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("body2", CubeListBuilder.create().mirror(false).texOffs(0, 55).addBox(-5.0F, 10.0F, -2.0F, 10.0F, 4.0F, 4.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("body3", CubeListBuilder.create().mirror(false).texOffs(28, 57).addBox(-3.0F, 14.0F, -2.0F, 6.0F, 3.0F, 4.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        return LayerDefinition.create(mesh, 64, 64);
    }

    static LayerDefinition skeletal_warrior() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("head", CubeListBuilder.create().mirror(false).texOffs(0, 0).addBox(-4.0F, -8.0F, -4.0F, 8.0F, 8.0F, 8.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("body", CubeListBuilder.create().mirror(false).texOffs(16, 16).addBox(-4.0F, -12.0F, -2.0F, 8.0F, 12.0F, 4.0F), PartPose.offsetAndRotation(0.0F, 12.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("rightarm", CubeListBuilder.create().mirror(false).texOffs(40, 16).addBox(-3.0F, -2.0F, -2.0F, 4.0F, 12.0F, 4.0F), PartPose.offsetAndRotation(-5.0F, 2.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("leftarm", CubeListBuilder.create().mirror(true).texOffs(40, 16).addBox(-1.0F, -2.0F, -2.0F, 4.0F, 12.0F, 4.0F), PartPose.offsetAndRotation(5.0F, 2.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("rightleg", CubeListBuilder.create().mirror(false).texOffs(0, 16).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 12.0F, 4.0F), PartPose.offsetAndRotation(-2.0F, 12.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("leftleg", CubeListBuilder.create().mirror(true).texOffs(0, 16).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 12.0F, 4.0F), PartPose.offsetAndRotation(2.0F, 12.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("bubble_dots", CubeListBuilder.create().texOffs(0, 64).addBox(-8.0F, -7.0F, 0.0F, 16.0F, 14.0F, 0.0F), PartPose.offset(0.0F, -18.0F, 0.0F));
        root.addOrReplaceChild("bubble_rock", CubeListBuilder.create().texOffs(32, 64).addBox(-8.0F, -7.0F, 0.0F, 16.0F, 14.0F, 0.0F), PartPose.offset(0.0F, -18.0F, 0.0F));
        root.addOrReplaceChild("bubble_paper", CubeListBuilder.create().texOffs(0, 78).addBox(-8.0F, -7.0F, 0.0F, 16.0F, 14.0F, 0.0F), PartPose.offset(0.0F, -18.0F, 0.0F));
        root.addOrReplaceChild("bubble_scissors", CubeListBuilder.create().texOffs(32, 78).addBox(-8.0F, -7.0F, 0.0F, 16.0F, 14.0F, 0.0F), PartPose.offset(0.0F, -18.0F, 0.0F));
        return LayerDefinition.create(mesh, 64, 128);
    }

    static LayerDefinition crypt_guardian() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("head", CubeListBuilder.create().mirror(false).texOffs(0, 0).addBox(-4.0F, -8.0F, -4.0F, 8.0F, 8.0F, 8.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("body", CubeListBuilder.create().mirror(false).texOffs(16, 16).addBox(-4.0F, 0.0F, -2.0F, 8.0F, 12.0F, 4.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("rightarm", CubeListBuilder.create().mirror(false).texOffs(40, 16).addBox(-1.0F, -2.0F, -1.0F, 2.0F, 12.0F, 2.0F), PartPose.offsetAndRotation(-5.0F, 2.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("leftarm", CubeListBuilder.create().mirror(true).texOffs(40, 16).addBox(-1.0F, -2.0F, -1.0F, 2.0F, 12.0F, 2.0F), PartPose.offsetAndRotation(5.0F, 2.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("rightleg", CubeListBuilder.create().mirror(false).texOffs(0, 16).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 12.0F, 2.0F), PartPose.offsetAndRotation(-2.0F, 12.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("leftleg", CubeListBuilder.create().mirror(true).texOffs(0, 16).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 12.0F, 2.0F), PartPose.offsetAndRotation(2.0F, 12.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        // Crypt helmet and boots, painted on the lower half of the texture
        root.getChild("head").addOrReplaceChild("crypt_helmet", CubeListBuilder.create().texOffs(0, 32)
            .addBox(-4.0F, -8.0F, -4.0F, 8.0F, 8.0F, 8.0F, new net.minecraft.client.model.geom.builders.CubeDeformation(1.0F)), PartPose.offset(0.0F, 0.0F, 0.0F));
        for (String leg : new String[]{"rightleg", "leftleg"}) {
            root.getChild(leg).addOrReplaceChild("crypt_boot", CubeListBuilder.create().mirror(leg.startsWith("left")).texOffs(0, 48)
                .addBox(-2.0F, 0.0F, -2.0F, 4.0F, 12.0F, 4.0F, new net.minecraft.client.model.geom.builders.CubeDeformation(0.25F)), PartPose.offset(0.0F, 0.0F, 0.0F));
        }
        return LayerDefinition.create(mesh, 64, 64);
    }

    static LayerDefinition titan() {
        return titanShape(net.minecraft.client.model.geom.builders.CubeDeformation.NONE);
    }

    static LayerDefinition titanShape(net.minecraft.client.model.geom.builders.CubeDeformation grow) {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("head", CubeListBuilder.create().mirror(true).texOffs(0, 0).addBox(-4.0F, -8.0F, -4.0F, 8.0F, 8.0F, 8.0F, grow), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("body", CubeListBuilder.create().mirror(true).texOffs(16, 16).addBox(-4.0F, 0.0F, -2.0F, 8.0F, 12.0F, 4.0F, grow), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("rightarm", CubeListBuilder.create().mirror(true).texOffs(40, 16).addBox(-3.0F, -2.0F, -2.0F, 4.0F, 12.0F, 4.0F, grow), PartPose.offsetAndRotation(-5.0F, 2.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("leftarm", CubeListBuilder.create().mirror(true).texOffs(40, 16).addBox(-1.0F, -2.0F, -2.0F, 4.0F, 12.0F, 4.0F, grow), PartPose.offsetAndRotation(5.0F, 2.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("rightleg", CubeListBuilder.create().mirror(true).texOffs(0, 16).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 12.0F, 4.0F, grow), PartPose.offsetAndRotation(-2.0F, 12.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("leftleg", CubeListBuilder.create().mirror(true).texOffs(0, 16).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 12.0F, 4.0F, grow), PartPose.offsetAndRotation(2.0F, 12.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("leftarmspike", CubeListBuilder.create().mirror(true).texOffs(32, 0).addBox(0.0F, -3.0F, -1.0F, 1.0F, 3.0F, 2.0F, grow), PartPose.offsetAndRotation(5.5F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("leftarmspike2", CubeListBuilder.create().mirror(true).texOffs(32, 6).addBox(-1.0F, -3.0F, -1.0F, 1.0F, 4.0F, 2.0F, grow), PartPose.offsetAndRotation(8.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.488692F));
        root.addOrReplaceChild("leftarmspike3", CubeListBuilder.create().mirror(true).texOffs(56, 0).addBox(-0.7F, -3.5F, -1.0F, 1.0F, 4.0F, 2.0F, grow), PartPose.offsetAndRotation(9.0F, -3.0F, 0.0F, 0.0F, 0.0F, -0.174533F));
        root.addOrReplaceChild("rightarmspike", CubeListBuilder.create().mirror(true).texOffs(50, 0).addBox(-1.0F, -3.0F, -1.0F, 1.0F, 3.0F, 2.0F, grow), PartPose.offsetAndRotation(-5.5F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("rightarmspike2", CubeListBuilder.create().mirror(true).texOffs(38, 0).addBox(0.0F, -3.0F, -1.0F, 1.0F, 4.0F, 2.0F, grow), PartPose.offsetAndRotation(-8.0F, 0.0F, 0.0F, 0.0F, 0.0F, -0.488692F));
        root.addOrReplaceChild("rightarmspike3", CubeListBuilder.create().mirror(true).texOffs(44, 0).addBox(-0.3F, -3.5F, -1.0F, 1.0F, 4.0F, 2.0F, grow), PartPose.offsetAndRotation(-9.0F, -3.0F, 0.0F, 0.0F, 0.0F, 0.174533F));
        return LayerDefinition.create(mesh, 64, 32);
    }

    static LayerDefinition nightmare() {
        return nightmareShape(CubeDeformation.NONE);
    }

    static LayerDefinition nightmareShape(CubeDeformation grow) {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("head", CubeListBuilder.create().mirror(false).texOffs(0, 0).addBox(-3.0F, -6.0F, -4.0F, 6.0F, 6.0F, 6.0F, grow), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("body", CubeListBuilder.create().mirror(false).texOffs(0, 12).addBox(-4.0F, 0.0F, -2.0F, 8.0F, 6.0F, 4.0F, grow), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.261799F, 0.0F, 0.0F));
        root.addOrReplaceChild("rightarm", CubeListBuilder.create().mirror(false).texOffs(24, 0).addBox(-3.0F, -2.0F, -2.0F, 3.0F, 12.0F, 4.0F, grow), PartPose.offsetAndRotation(-4.0F, 2.0F, 0.0F, -0.698132F, 0.0F, 0.0F));
        root.addOrReplaceChild("leftarm", CubeListBuilder.create().mirror(false).texOffs(24, 0).addBox(0.0F, -2.0F, -2.0F, 3.0F, 12.0F, 4.0F, grow), PartPose.offsetAndRotation(4.0F, 2.0F, 0.0F, -0.698132F, 0.0F, 0.0F));
        root.addOrReplaceChild("body2", CubeListBuilder.create().mirror(false).texOffs(31, 23).addBox(-3.0F, 6.0F, -2.0F, 6.0F, 3.0F, 4.0F, grow), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.261799F, 0.0F, 0.0F));
        root.addOrReplaceChild("body3", CubeListBuilder.create().mirror(false).texOffs(19, 22).addBox(-1.0F, 9.0F, -2.0F, 2.0F, 2.0F, 4.0F, grow), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.261799F, 0.0F, 0.0F));
        root.addOrReplaceChild("rightarmweapon1", CubeListBuilder.create().mirror(false).texOffs(44, 0).addBox(-4.0F, 1.0F, -1.0F, 1.0F, 2.0F, 2.0F, grow), PartPose.offsetAndRotation(-4.0F, 2.0F, 0.0F, -0.698132F, 0.0F, 0.0F));
        root.addOrReplaceChild("rightarmweapon2", CubeListBuilder.create().mirror(false).texOffs(38, 0).addBox(-5.0F, -5.0F, -1.0F, 1.0F, 21.0F, 2.0F, grow), PartPose.offsetAndRotation(-4.0F, 2.0F, 0.0F, -0.698132F, 0.0F, 0.0F));
        root.addOrReplaceChild("leftarmweapon1", CubeListBuilder.create().mirror(false).texOffs(44, 0).addBox(3.0F, 1.0F, -1.0F, 1.0F, 2.0F, 2.0F, grow), PartPose.offsetAndRotation(4.0F, 2.0F, 0.0F, -0.698132F, 0.0F, 0.0F));
        root.addOrReplaceChild("leftarmweapon2", CubeListBuilder.create().mirror(false).texOffs(38, 0).addBox(4.0F, -5.0F, -1.0F, 1.0F, 21.0F, 2.0F, grow), PartPose.offsetAndRotation(4.0F, 2.0F, 0.0F, -0.698132F, 0.0F, 0.0F));
        return LayerDefinition.create(mesh, 64, 32);
    }

    static LayerDefinition juggernaut() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("rightshoulder", CubeListBuilder.create().mirror(true).texOffs(40, 0).addBox(-5.0F, -4.0F, -3.0F, 6.0F, 6.0F, 6.0F), PartPose.offsetAndRotation(-4.0F, 2.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("leftshoulder", CubeListBuilder.create().mirror(true).texOffs(40, 0).addBox(-1.0F, -4.0F, -3.0F, 6.0F, 6.0F, 6.0F), PartPose.offsetAndRotation(6.0F, 2.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("head", CubeListBuilder.create().mirror(true).texOffs(0, 0).addBox(-4.0F, -8.0F, -4.0F, 8.0F, 8.0F, 8.0F), PartPose.offsetAndRotation(1.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("body", CubeListBuilder.create().mirror(true).texOffs(34, 16).addBox(-5.0F, 0.0F, -2.0F, 10.0F, 12.0F, 4.0F), PartPose.offsetAndRotation(1.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("chest", CubeListBuilder.create().mirror(true).texOffs(32, 12).addBox(-5.0F, 0.0F, -3.0F, 10.0F, 6.0F, 6.0F), PartPose.offsetAndRotation(1.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("rightarm", CubeListBuilder.create().mirror(true).texOffs(0, 16).addBox(-4.0F, -2.0F, -2.0F, 5.0F, 12.0F, 4.0F), PartPose.offsetAndRotation(-4.0F, 2.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("leftarm", CubeListBuilder.create().mirror(true).texOffs(0, 16).addBox(-1.0F, -2.0F, -2.0F, 5.0F, 12.0F, 4.0F), PartPose.offsetAndRotation(6.0F, 2.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("rightleg", CubeListBuilder.create().mirror(true).texOffs(0, 16).addBox(-3.0F, 0.0F, -2.0F, 5.0F, 12.0F, 4.0F), PartPose.offsetAndRotation(-1.0F, 12.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("leftleg", CubeListBuilder.create().mirror(true).texOffs(0, 16).addBox(-2.0F, 0.0F, -2.0F, 5.0F, 12.0F, 4.0F), PartPose.offsetAndRotation(3.0F, 12.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        return LayerDefinition.create(mesh, 64, 32);
    }

    static LayerDefinition colossus() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("rightshoulder", CubeListBuilder.create().mirror(true).texOffs(40, 0).addBox(-5.0F, -4.0F, -3.0F, 6.0F, 6.0F, 6.0F), PartPose.offsetAndRotation(-6.0F, 2.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("rightarm", CubeListBuilder.create().mirror(true).texOffs(0, 16).addBox(-5.0F, -2.0F, -2.0F, 5.0F, 12.0F, 4.0F), PartPose.offsetAndRotation(-5.0F, 2.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("leftshoulder", CubeListBuilder.create().mirror(true).texOffs(40, 0).addBox(-1.0F, -4.0F, -3.0F, 6.0F, 6.0F, 6.0F), PartPose.offsetAndRotation(6.0F, 2.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("leftarm", CubeListBuilder.create().mirror(true).texOffs(0, 16).addBox(0.0F, -2.0F, -2.0F, 5.0F, 12.0F, 4.0F), PartPose.offsetAndRotation(5.0F, 2.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("head", CubeListBuilder.create().mirror(true).texOffs(0, 0).addBox(-4.0F, -8.0F, -4.0F, 8.0F, 8.0F, 8.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("body", CubeListBuilder.create().mirror(true).texOffs(34, 16).addBox(-5.0F, 0.0F, -2.0F, 10.0F, 12.0F, 4.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("chest", CubeListBuilder.create().mirror(true).texOffs(32, 12).addBox(-5.0F, 0.0F, -3.0F, 10.0F, 6.0F, 6.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("rightleg", CubeListBuilder.create().mirror(true).texOffs(0, 16).addBox(-3.0F, 0.0F, -2.0F, 5.0F, 12.0F, 4.0F), PartPose.offsetAndRotation(-2.0F, 12.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("leftleg", CubeListBuilder.create().mirror(true).texOffs(0, 16).addBox(-2.0F, 0.0F, -2.0F, 5.0F, 12.0F, 4.0F), PartPose.offsetAndRotation(2.0F, 12.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        return LayerDefinition.create(mesh, 64, 32);
    }

    static LayerDefinition hundir() {
        return hundirShape(net.minecraft.client.model.geom.builders.CubeDeformation.NONE);
    }

    /** The same shape, a little bigger, for the enraged aura. */
    static LayerDefinition hundirShape(net.minecraft.client.model.geom.builders.CubeDeformation grow) {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("head", CubeListBuilder.create().mirror(true).texOffs(0, 0).addBox(-4.0F, -8.0F, -3.0F, 8.0F, 8.0F, 4.0F, grow), PartPose.offsetAndRotation(0.0F, -7.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("body", CubeListBuilder.create().mirror(true).texOffs(0, 12).addBox(-8.0F, -7.0F, -2.0F, 16.0F, 17.0F, 4.0F, grow), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("body2", CubeListBuilder.create().mirror(true).texOffs(0, 55).addBox(-5.0F, 10.0F, -2.0F, 10.0F, 5.0F, 4.0F, grow), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("body3", CubeListBuilder.create().mirror(true).texOffs(28, 57).addBox(-3.0F, 15.0F, -2.0F, 6.0F, 3.0F, 4.0F, grow), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("rightshoulder", CubeListBuilder.create().mirror(true).texOffs(0, 36).addBox(-6.0F, -4.0F, -3.0F, 7.0F, 7.0F, 6.0F, grow), PartPose.offsetAndRotation(-9.0F, -6.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("rightarm", CubeListBuilder.create().mirror(true).texOffs(40, 12).addBox(-5.0F, 3.0F, -2.0F, 4.0F, 15.0F, 4.0F, grow), PartPose.offsetAndRotation(-9.0F, -6.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("rightwristlet", CubeListBuilder.create().mirror(true).texOffs(26, 36).addBox(-6.0F, 8.0F, -3.0F, 6.0F, 3.0F, 6.0F, grow), PartPose.offsetAndRotation(-9.0F, -6.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("leftshoulder", CubeListBuilder.create().mirror(true).texOffs(0, 36).addBox(1.0F, -4.0F, -3.0F, 7.0F, 7.0F, 6.0F, grow), PartPose.offsetAndRotation(7.0F, -6.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("leftarm", CubeListBuilder.create().mirror(true).texOffs(40, 12).addBox(2.0F, 3.0F, -2.0F, 4.0F, 15.0F, 4.0F, grow), PartPose.offsetAndRotation(8.0F, -6.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("leftwristlet", CubeListBuilder.create().mirror(true).texOffs(26, 36).addBox(1.0F, 8.0F, -3.0F, 6.0F, 3.0F, 6.0F, grow), PartPose.offsetAndRotation(8.0F, -6.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("rightspike", CubeListBuilder.create().mirror(true).texOffs(48, 53).addBox(-3.0F, -12.0F, -2.0F, 3.0F, 7.0F, 4.0F, grow), PartPose.offsetAndRotation(-9.0F, -6.0F, 0.0F, 0.0F, 0.0F, -0.785398F));
        root.addOrReplaceChild("leftspike", CubeListBuilder.create().mirror(true).texOffs(48, 53).addBox(1.0F, -13.0F, -2.0F, 3.0F, 7.0F, 4.0F, grow), PartPose.offsetAndRotation(7.0F, -6.0F, 0.0F, 0.0F, 0.0F, 0.785398F));
        root.addOrReplaceChild("leftshard", CubeListBuilder.create().mirror(true).texOffs(50, 36).addBox(5.0F, -17.0F, 2.0F, 3.0F, 12.0F, 3.0F, grow), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("rightshard", CubeListBuilder.create().mirror(true).texOffs(50, 36).addBox(-8.0F, -17.0F, 2.0F, 3.0F, 12.0F, 3.0F, grow), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        return LayerDefinition.create(mesh, 64, 64);
    }

    static LayerDefinition infernos() {
        return infernosShape(CubeDeformation.NONE);
    }

    static LayerDefinition infernosShape(CubeDeformation grow) {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("head", CubeListBuilder.create().mirror(true).texOffs(0, 0).addBox(-4.0F, -8.0F, -4.0F, 8.0F, 8.0F, 8.0F, grow), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("body", CubeListBuilder.create().mirror(true).texOffs(16, 24).addBox(-4.0F, 0.0F, -2.0F, 8.0F, 4.0F, 4.0F, grow), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("rightarm", CubeListBuilder.create().mirror(true).texOffs(40, 16).addBox(-3.0F, -2.0F, -2.0F, 4.0F, 12.0F, 4.0F, grow), PartPose.offsetAndRotation(-5.0F, 2.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("leftarm", CubeListBuilder.create().mirror(true).texOffs(40, 16).addBox(-1.0F, -2.0F, -2.0F, 4.0F, 12.0F, 4.0F, grow), PartPose.offsetAndRotation(5.0F, 2.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("rightleg", CubeListBuilder.create().mirror(true).texOffs(0, 16).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 12.0F, 4.0F, grow), PartPose.offsetAndRotation(-2.0F, 12.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("leftleg", CubeListBuilder.create().mirror(true).texOffs(0, 16).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 12.0F, 4.0F, grow), PartPose.offsetAndRotation(2.0F, 12.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("body2", CubeListBuilder.create().mirror(true).texOffs(16, 16).addBox(-4.0F, 9.0F, -2.0F, 8.0F, 3.0F, 4.0F, grow), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("tooth", CubeListBuilder.create().mirror(true).texOffs(32, 0).addBox(-2.0F, 4.0F, -2.0F, 1.0F, 2.0F, 1.0F, grow), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("tooth2", CubeListBuilder.create().mirror(true).texOffs(32, 0).addBox(1.0F, 4.0F, -2.0F, 1.0F, 2.0F, 1.0F, grow), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("tooth3", CubeListBuilder.create().mirror(true).texOffs(32, 0).addBox(-3.0F, 7.0F, -2.0F, 1.0F, 2.0F, 1.0F, grow), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("tooth4", CubeListBuilder.create().mirror(true).texOffs(32, 0).addBox(2.0F, 7.0F, -2.0F, 1.0F, 2.0F, 1.0F, grow), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("tooth5", CubeListBuilder.create().mirror(true).texOffs(36, 0).addBox(-3.0F, 4.0F, -2.0F, 1.0F, 1.0F, 1.0F, grow), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("tooth6", CubeListBuilder.create().mirror(true).texOffs(36, 0).addBox(-1.0F, 4.0F, -2.0F, 1.0F, 1.0F, 1.0F, grow), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("tooth7", CubeListBuilder.create().mirror(true).texOffs(36, 0).addBox(0.0F, 4.0F, -2.0F, 1.0F, 1.0F, 1.0F, grow), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("tooth8", CubeListBuilder.create().mirror(true).texOffs(36, 0).addBox(2.0F, 4.0F, -2.0F, 1.0F, 1.0F, 1.0F, grow), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("tooth9", CubeListBuilder.create().mirror(true).texOffs(36, 0).addBox(3.0F, 8.0F, -2.0F, 1.0F, 1.0F, 1.0F, grow), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("tooth10", CubeListBuilder.create().mirror(true).texOffs(36, 0).addBox(-2.0F, 8.0F, -2.0F, 1.0F, 1.0F, 1.0F, grow), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("tooth11", CubeListBuilder.create().mirror(true).texOffs(36, 0).addBox(1.0F, 8.0F, -2.0F, 1.0F, 1.0F, 1.0F, grow), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("tooth12", CubeListBuilder.create().mirror(true).texOffs(36, 0).addBox(-4.0F, 8.0F, -2.0F, 1.0F, 1.0F, 1.0F, grow), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("spike", CubeListBuilder.create().mirror(true).texOffs(40, 0).addBox(-1.0F, -7.0F, -1.0F, 1.0F, 4.0F, 2.0F, grow), PartPose.offsetAndRotation(-5.0F, 2.0F, 0.0F, 0.0F, 0.0F, -0.785398F));
        root.addOrReplaceChild("spike2", CubeListBuilder.create().mirror(true).texOffs(40, 0).addBox(0.0F, -7.0F, -1.0F, 1.0F, 4.0F, 2.0F, grow), PartPose.offsetAndRotation(5.0F, 2.0F, 0.0F, 0.0F, 0.0F, 0.785398F));
        root.addOrReplaceChild("shoulder", CubeListBuilder.create().mirror(true).texOffs(42, 4).addBox(-4.0F, -3.0F, -3.0F, 5.0F, 6.0F, 6.0F, grow), PartPose.offsetAndRotation(-5.0F, 2.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("shoulder2", CubeListBuilder.create().mirror(true).texOffs(42, 4).addBox(-1.0F, -3.0F, -3.0F, 5.0F, 6.0F, 6.0F, grow), PartPose.offsetAndRotation(5.0F, 2.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        return LayerDefinition.create(mesh, 64, 32);
    }
}
