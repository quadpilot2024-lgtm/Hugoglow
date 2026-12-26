package de.hugoglow.mixin;

import net.minecraft.item.ItemStack;
import net.minecraft.entity.decoration.DisplayEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(DisplayEntity.ItemDisplayEntity.class)
public interface ItemDisplayInvoker {
    @Invoker("setItemStack")
    void hugoglow$setStack(ItemStack value);
}
