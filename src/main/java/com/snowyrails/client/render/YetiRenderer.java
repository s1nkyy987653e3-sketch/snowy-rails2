package com.snowyrails.client.render;

import com.snowyrails.SnowyRailsMod;
import com.snowyrails.client.model.YetiModel;
import com.snowyrails.entity.YetiBossEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

/**
 * Renders the hunched yeti with its detailed matted-fur texture.
 *
 * <p>While enraged the outer layer glows slightly (see-through red-shifted overlay), and the
 * ground shadow is scaled up so the four-block silhouette reads correctly at a distance.</p>
 */
public class YetiRenderer extends MobRenderer<YetiBossEntity, YetiModel> {

    private static final ResourceLocation TEXTURE =
            new ResourceLocation(SnowyRailsMod.MOD_ID, "textures/entity/yeti.png");
    private static final ResourceLocation TEXTURE_ENRAGED =
            new ResourceLocation(SnowyRailsMod.MOD_ID, "textures/entity/yeti_enraged.png");

    public YetiRenderer(EntityRendererProvider.Context context) {
        super(context, new YetiModel(context.bakeLayer(YetiModel.LAYER_LOCATION)), 1.15F);
        this.shadowRadius = 1.6F;
    }

    @Override
    public ResourceLocation getTextureLocation(YetiBossEntity entity) {
        return entity.isEnraged() ? TEXTURE_ENRAGED : TEXTURE;
    }
}
