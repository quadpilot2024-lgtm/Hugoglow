package de.hugoglow.mixin;

import net.minecraft.entity.decoration.DisplayEntity;
import net.minecraft.util.math.AffineTransformation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(DisplayEntity.class)
public interface DisplayInvoker {
    @Invoker("setTransformation")
    void hugoglow$setTransformation(AffineTransformation value);

    @Invoker("setBillboardMode")
    void hugoglow$setBillboard(DisplayEntity.BillboardMode value);
}
