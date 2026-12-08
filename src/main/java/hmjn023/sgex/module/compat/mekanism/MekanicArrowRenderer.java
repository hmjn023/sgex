package hmjn023.sgex.module.compat.mekanism;

import net.minecraft.client.renderer.entity.ArrowRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.NotNull;

/** Client renderer for {@link MekanicProjectile}. */
public class MekanicArrowRenderer extends ArrowRenderer<MekanicProjectile> {
    private static final ResourceLocation TEXTURE =
            ResourceLocation.withDefaultNamespace("textures/entity/projectiles/spectral_arrow.png");

    public MekanicArrowRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public @NotNull ResourceLocation getTextureLocation(@NotNull MekanicProjectile entity) {
        return TEXTURE;
    }
}
