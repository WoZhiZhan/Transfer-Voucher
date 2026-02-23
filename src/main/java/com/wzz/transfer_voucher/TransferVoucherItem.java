package com.wzz.transfer_voucher;

import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.core.registries.Registries;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class TransferVoucherItem extends Item {

    private static final String TAG_X = "RecordedX";
    private static final String TAG_Y = "RecordedY";
    private static final String TAG_Z = "RecordedZ";
    private static final String TAG_DIM = "RecordedDim";

    public TransferVoucherItem(Properties props) {
        super(props);
    }

    private static final String TAG_ENHANCED = "Enhanced";

    public static boolean isEnhanced(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        return tag != null && tag.getBoolean(TAG_ENHANCED);
    }

    public static void setEnhanced(ItemStack stack) {
        stack.getOrCreateTag().putBoolean(TAG_ENHANCED, true);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Player player = context.getPlayer();
        if (player == null || context.getLevel().isClientSide) return InteractionResult.PASS;

        ItemStack stack = context.getItemInHand();
        CompoundTag tag = stack.getOrCreateTag();
        if (!player.isShiftKeyDown()) {
            if (tag.contains("RecordedDim")) {
                player.sendSystemMessage(Component.literal("§c此传送券已被记录，如需更改记录位置请按Shift左键取消当前记录。"));
                return InteractionResult.PASS;
            }
            var pos = context.getClickedPos().relative(context.getClickedFace());
            tag.putDouble(TAG_X, pos.getX() + 0.5);
            tag.putDouble(TAG_Y, pos.getY());
            tag.putDouble(TAG_Z, pos.getZ() + 0.5);
            tag.putString(TAG_DIM, context.getLevel().dimension().location().toString());
            player.sendSystemMessage(Component.literal("位置已记录: ")
                    .withStyle(ChatFormatting.GREEN)
                    .append(Component.literal(pos.getX() + ", " + pos.getY() + ", " + pos.getZ())
                            .withStyle(ChatFormatting.WHITE)));
            return InteractionResult.SUCCESS;
        } else {
            if (hasRecorded(stack)) {
                player.startUsingItem(context.getHand());
                return InteractionResult.CONSUME;
            }
        }
        return InteractionResult.PASS;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.isShiftKeyDown() && hasRecorded(stack)) {
            player.startUsingItem(hand);
            return InteractionResultHolder.consume(stack);
        }
        return InteractionResultHolder.pass(stack);
    }

    @Override
    public void onUseTick(Level level, LivingEntity entity, ItemStack stack, int remainingTicks) {
        if (level.isClientSide) return;
        if (!(entity instanceof ServerPlayer player)) return;

        int total = getUseDuration(stack);           // 60
        int elapsed = total - remainingTicks;
        int secondsLeft = (remainingTicks + 19) / 20;

        if (elapsed % 20 == 0) {
            String bar = "█".repeat(elapsed / 20) + "░".repeat(remainingTicks / 20);
            player.displayClientMessage(
                    Component.literal("传送中 [" + bar + "] " + secondsLeft + "s")
                            .withStyle(ChatFormatting.AQUA), true);
        }
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        if (!(entity instanceof ServerPlayer player)) return stack;

        CompoundTag tag = stack.getTag();
        if (tag == null || !hasRecorded(stack)) return stack;

        double x = tag.getDouble(TAG_X);
        double y = tag.getDouble(TAG_Y);
        double z = tag.getDouble(TAG_Z);
        String dimStr = tag.getString(TAG_DIM);
        ResourceKey<Level> targetDim = ResourceKey.create(Registries.DIMENSION,
                new ResourceLocation(dimStr));

        ServerLevel targetLevel = player.getServer().getLevel(targetDim);
        if (targetLevel == null) {
            player.sendSystemMessage(Component.literal("目标维度不存在！")
                    .withStyle(ChatFormatting.RED));
            return stack;
        }

        ModNetwork.sendToPlayer(player, new TeleportAnimationPacket());

        if (player.level().dimension().equals(targetDim)) {
            player.teleportTo(x, y, z);
        } else {
            player.teleportTo(targetLevel, x, y, z,
                    player.getYRot(), player.getXRot());
        }

        player.displayClientMessage(Component.literal("传送成功！")
                .withStyle(ChatFormatting.GREEN), true);

        stack.shrink(1);
        return stack.isEmpty() ? ItemStack.EMPTY : stack;
    }

    @Override
    public int getUseDuration(ItemStack stack) {
        return 60;
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.BOW;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level,
                                List<Component> tooltip, TooltipFlag flag) {
        CompoundTag tag = stack.getTag();
        if (tag != null && hasRecorded(stack)) {
            int x = (int) tag.getDouble(TAG_X);
            int y = (int) tag.getDouble(TAG_Y);
            int z = (int) tag.getDouble(TAG_Z);
            String dim = tag.getString(TAG_DIM).replace("minecraft:", "");
            tooltip.add(Component.literal("已记录: " + x + ", " + y + ", " + z)
                    .withStyle(ChatFormatting.AQUA));
            tooltip.add(Component.literal("维度: " + dim)
                    .withStyle(ChatFormatting.GRAY));
            tooltip.add(Component.literal("Shift+右键 长按3秒传送")
                    .withStyle(ChatFormatting.YELLOW));
            tooltip.add(Component.literal("Shift+左键 取消记录")
                    .withStyle(ChatFormatting.RED));
        } else {
            tooltip.add(Component.literal("右键方块记录传送位置")
                    .withStyle(ChatFormatting.GRAY));
        }
        if (isEnhanced(stack)) {
            tooltip.add(Component.literal("☠ 死亡时自动传送回记录点")
                    .withStyle(ChatFormatting.LIGHT_PURPLE));
            tooltip.add(Component.literal("※ 传送后物品消耗")
                    .withStyle(ChatFormatting.DARK_GRAY));
        }
    }

    @Override
    public void onCraftedBy(ItemStack stack, Level level, Player player) {
        if (level.isClientSide || isEnhanced(stack)) return;
        AbstractContainerMenu menu = player.containerMenu;
        Slot voucherSlot = menu.slots.stream()
                .filter(slot -> slot.container instanceof CraftingContainer)
                .filter(slot -> slot.getItem().getItem() instanceof TransferVoucherItem)
                .findFirst()
                .orElse(null);

        if (voucherSlot == null) return;
        ItemStack ingredient = voucherSlot.getItem();
        if (ingredient.hasTag()) {
            stack.setTag(ingredient.getTag().copy());
        }
        setEnhanced(stack);
    }

    @Override
    public boolean onEntitySwing(ItemStack stack, LivingEntity entity) {
        if (entity instanceof Player player && player.isShiftKeyDown() && !entity.level().isClientSide) {
            if (hasRecorded(stack)) {
                clearRecorded(stack);
                player.sendSystemMessage(Component.literal("已取消记录的位置")
                        .withStyle(ChatFormatting.RED));
            }
            return true;
        }
        return false;
    }

    public static boolean hasRecorded(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        return tag != null && tag.contains(TAG_X);
    }

    public static void clearRecorded(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        if (tag == null) return;
        tag.remove(TAG_X);
        tag.remove(TAG_Y);
        tag.remove(TAG_Z);
        tag.remove(TAG_DIM);
    }
}