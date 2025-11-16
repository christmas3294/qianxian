package com.atsuishio.superbwarfare.client.model.entity;

import com.atsuishio.superbwarfare.ModUtils;
import com.atsuishio.superbwarfare.entity.vehicle.Bmp2Entity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class Bmp2Model extends GeoModel<Bmp2Entity> {

    @Override
    // 复用 LAV 动画文件，带动炮塔与履带动作。
    public ResourceLocation getAnimationResource(Bmp2Entity entity) {
        return ModUtils.loc("animations/lav.animation.json");
    }

    @Override
    // geo 模型描述 BMP-2 车体骨骼，供渲染器与动画使用。
    public ResourceLocation getModelResource(Bmp2Entity entity) {
        return ModUtils.loc("geo/bmp2.geo.json");
//        Player player = Minecraft.getInstance().player;
//
//        int distance = 0;
//
//        if (player != null) {
//            distance = (int) player.position().distanceTo(entity.position());
//        }
//
//        if (distance < 32) {
//            return ModUtils.loc("geo/Bmp2.geo.json");
//        } else {
//            return ModUtils.loc("geo/speedboat.lod1.geo.json");
//        }
    }

    @Override
    public ResourceLocation getTextureResource(Bmp2Entity entity) {
        return ModUtils.loc("textures/entity/bmp2.png");
    }
}
