package com.wzz.transfer_voucher;

import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundEntityEventPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import java.util.ArrayList;
import java.util.List;

@Mod(ModMain.MODID)
public class ModMain {
    public static final String MODID = "transfer_voucher";

    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, MODID);

    public static final RegistryObject<Item> TRANSFER_VOUCHER = ITEMS.register("transfer_voucher",
            () -> new TransferVoucherItem(new Item.Properties().stacksTo(16)));

    @SuppressWarnings("removal")
    public ModMain() {
        IEventBus modEventBus = FMLJavaModLoadingContext.get().getModEventBus();
        ITEMS.register(modEventBus);
        modEventBus.addListener(this::addCreative);
        MinecraftForge.EVENT_BUS.register(this);
        ModNetwork.register();
    }

    @SubscribeEvent
    public void onLivingDamage(LivingDamageEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (player.getHealth() - event.getAmount() > 0) return;
        List<ItemStack> candidates = new ArrayList<>();
        candidates.add(player.getMainHandItem());
        candidates.add(player.getOffhandItem());
        candidates.addAll(player.getInventory().items);
        for (ItemStack stack : candidates) {
            if (!(stack.getItem() instanceof TransferVoucherItem)) continue;
            if (!TransferVoucherItem.isEnhanced(stack)) continue;
            if (!TransferVoucherItem.hasRecorded(stack)) continue;

            CompoundTag tag = stack.getTag();
            double x = tag.getDouble("RecordedX");
            double y = tag.getDouble("RecordedY");
            double z = tag.getDouble("RecordedZ");
            ResourceKey<Level> targetDim = ResourceKey.create(Registries.DIMENSION,
                    new ResourceLocation(tag.getString("RecordedDim")));

            ServerLevel targetLevel = player.getServer().getLevel(targetDim);
            if (targetLevel == null) {
                player.sendSystemMessage(Component.literal("传送券：目标维度不存在，传送失败！")
                        .withStyle(ChatFormatting.RED));
                return;
            }
            event.setAmount(0);
            player.setHealth(4.0f);
            player.removeAllEffects();
            player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 200, 1));
            player.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 600, 1));
            player.addEffect(new MobEffectInstance(MobEffects.JUMP, 300, 1));
            player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 300, 1));
            ModNetwork.sendToPlayer(player, new TeleportAnimationPacket());
            if (player.level().dimension().equals(targetDim)) {
                player.teleportTo(x, y, z);
            } else {
                player.teleportTo(targetLevel, x, y, z, player.getYRot(), player.getXRot());
            }
            player.displayClientMessage(Component.literal("☠ 强化传送券将你从死亡中拉了回来！")
                    .withStyle(ChatFormatting.LIGHT_PURPLE), true);
            player.connection.send(new ClientboundEntityEventPacket(player, (byte) 35));
            stack.shrink(1);
            return;
        }
    }

    private void addCreative(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) {
            event.accept(TRANSFER_VOUCHER);
        }
    }
}