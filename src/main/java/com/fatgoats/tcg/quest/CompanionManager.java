package com.fatgoats.tcg.quest;

import com.fatgoats.tcg.FatGoatsMod;
import com.fatgoats.tcg.data.CardHelper;
import com.fatgoats.tcg.network.ModNetwork;
import com.fatgoats.tcg.network.S2CCompanionPacket;
import com.fatgoats.tcg.network.S2COpenScreenPacket;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import static com.fatgoats.tcg.data.FlightSequence.*;

/** The real card stays in the inventory. The server owns exactly one projection per player. */
@Mod.EventBusSubscriber(modid=FatGoatsMod.MODID)
public final class CompanionManager {
    private CompanionManager() {}
    private static final Map<UUID,Flight> active=new HashMap<>();
    private static final Map<UUID,Choice> choices=new HashMap<>();

    private record Choice(UUID receipt,InteractionHand hand,ItemStack stack,long until) {}
    private static final class Flight {
        final UUID key=UUID.randomUUID();
        final String id;
        ItemStack source,next;
        long since;
        boolean returning;
        Launch launch;
        Flight(ServerPlayer sp,ItemStack stack) {
            source=stack;
            id=CardHelper.getDef(stack).id();
            aim(sp);
        }
        void aim(ServerPlayer sp) {
            since=sp.level().getGameTime();
            boolean mainRight=sp.getMainArm()==HumanoidArm.RIGHT;
            boolean right=sp.getOffhandItem()==source ? !mainRight : mainRight;
            launch=new Launch(Mth.wrapDegrees(sp.getYRot()),Mth.clamp(sp.getXRot(),-25f,15f),right);
        }
        int age(ServerPlayer sp) {
            return (int)Math.max(0,Math.min(FLY,sp.level().getGameTime()-since));
        }
        boolean matches(ItemStack stack) {
            return stack.getCount()==1 && key.equals(CardHelper.flight(stack))
                    && CardHelper.isCard(stack) && CardHelper.getDef(stack).id().equals(id);
        }
        S2CCompanionPacket packet(ServerPlayer sp) {
            return new S2CCompanionPacket(sp.getUUID(),key,id,CardHelper.isFoil(source),
                    CardHelper.getGrade(source),CardHelper.getSleeve(source),returning,age(sp),launch,
                    CardHelper.getFinish(source).id());
        }
    }

    public static S2COpenScreenPacket inspect(ServerPlayer sp,InteractionHand hand) {
        ItemStack stack=sp.getItemInHand(hand);
        if(!CardHelper.isCard(stack) || CardHelper.getDef(stack)==null) {
            return S2COpenScreenPacket.binder();
        }
        var open=S2COpenScreenPacket.inspector(CardHelper.getDef(stack).id(),CardHelper.isFoil(stack),CardHelper.getGrade(stack),false);
        UUID receipt=UUID.randomUUID();
        choices.put(sp.getUUID(),new Choice(receipt,hand,stack,sp.level().getGameTime()+1200));
        open.payload().putUUID("Receipt",receipt);
        open.payload().putBoolean("Offhand",hand==InteractionHand.OFF_HAND);
        return open;
    }

    public static void select(ServerPlayer sp,UUID receipt) {
        UUID owner=sp.getUUID();
        Choice choice=choices.get(owner);
        if(choice==null || !choice.receipt.equals(receipt))return;
        choices.remove(owner);
        ItemStack stack=sp.getItemInHand(choice.hand);
        long now=sp.level().getGameTime();
        if(sp.isSpectator() || !sp.isAlive() || stack!=choice.stack || !CardHelper.isCard(stack) || CardHelper.isTrophyPhoto(stack) || now>choice.until) {
            tell(sp,"Hold the card and reopen its inspector.");
            return;
        }
        Flight current=active.get(owner);
        if(current!=null && (current.returning || current.age(sp)<FLY)){
            tell(sp,"Wait for the rift to close.");
            return;
        }
        boolean recall=current!=null && current.matches(stack);
        if(!recall && stack.getCount()>1 && sp.getInventory().getFreeSlot()<0){
            tell(sp,"Free one inventory slot to separate this card from the stack.");
            return;
        }
        if(current==null) {summon(sp,stack);return;}
        current.returning=true;
        current.next=recall?null:stack;
        current.aim(sp);
        broadcast(sp,current);
        sound(sp,SoundEvents.ENDERMAN_TELEPORT,.46f,.68f);
    }

    private static void summon(ServerPlayer sp,ItemStack stack) {
        var inv=sp.getInventory();
        // A queued swap can finish after a player scrolls to another slot, but
        // cannot use a card that has since been stored, traded or dropped.
        boolean carried=false;
        for(int i=0;i<inv.getContainerSize();i++) if(inv.getItem(i)==stack){carried=true;break;}
        if(!carried || !CardHelper.isCard(stack)){
            tell(sp,"Summon cancelled. The selected card left your inventory.");
            return;
        }
        stack.removeTagKey(CardHelper.FLIGHT);
        if(stack.getCount()>1){
            int free=inv.getFreeSlot();
            if(free<0){tell(sp,"Free one inventory slot and summon again.");return;}
            inv.setItem(free,stack.split(stack.getCount()-1));
        }
        Flight f=new Flight(sp,stack);
        stack.getOrCreateTag().putUUID(CardHelper.FLIGHT,f.key);
        active.put(sp.getUUID(),f);
        inv.setChanged();
        sp.containerMenu.broadcastChanges();
        broadcast(sp,f);
        sound(sp,SoundEvents.BOOK_PAGE_TURN,.9f,.78f);
    }

    static S2CCompanionPacket snapshot(ServerPlayer owner){
        var f=active.get(owner.getUUID());
        return f==null?S2CCompanionPacket.clear(owner.getUUID()):f.packet(owner);
    }
    private static void broadcast(ServerPlayer sp,Flight f){
        ModNetwork.sendToTrackingAndSelf(sp,f.packet(sp));
    }
    private static void sound(ServerPlayer sp,SoundEvent sound,float volume,float pitch){
        sp.level().playSound(null,sp.blockPosition(),sound,SoundSource.PLAYERS,volume,pitch);
    }
    private static void tell(ServerPlayer sp,String text){sp.displayClientMessage(Component.literal(text),true);}

    private static void clear(ServerPlayer sp){
        var f=active.remove(sp.getUUID());
        if(f==null)return;
        if(f.key.equals(CardHelper.flight(f.source)))f.source.removeTagKey(CardHelper.FLIGHT);
        var inv=sp.getInventory();
        for(int i=0;i<inv.getContainerSize();i++){
            var stack=inv.getItem(i);
            if(f.key.equals(CardHelper.flight(stack)))stack.removeTagKey(CardHelper.FLIGHT);
        }
        inv.setChanged();
        ModNetwork.sendToTrackingAndSelf(sp,S2CCompanionPacket.clear(sp.getUUID()));
    }

    /** Stale item NBT never grants a projection, including saved or transferred stacks. */
    public static void clean(ServerPlayer sp,ItemStack stack) {
        if(CardHelper.flight(stack)==null)return;
        var f=active.get(sp.getUUID());
        if(f==null || !f.matches(stack))stack.removeTagKey(CardHelper.FLIGHT);
    }

    // Run once per server tick, independent of movement packets and connection ticks.
    @SubscribeEvent public static void tick(TickEvent.ServerTickEvent e){
        if(e.phase!=TickEvent.Phase.END || (active.isEmpty() && choices.isEmpty()))return;
        for(ServerPlayer sp:e.getServer().getPlayerList().getPlayers()) update(sp);
    }

    private static void update(ServerPlayer sp){
        var choice=choices.get(sp.getUUID());
        if(choice!=null && sp.level().getGameTime()>choice.until)choices.remove(sp.getUUID());
        Flight f=active.get(sp.getUUID());
        if(f==null)return;
        if(!sp.isAlive()||sp.isSpectator()){clear(sp);return;}
        // Moving inventory items can replace the Java object. Follow only the server-issued link.
        ItemStack found=null;
        var inv=sp.getInventory();
        for(int i=0;i<inv.getContainerSize();i++){
            var s=inv.getItem(i);
            if(!f.matches(s))continue;
            if(found==null)found=s;
            else if(s==f.source){found.removeTagKey(CardHelper.FLIGHT);found=s;}
            else s.removeTagKey(CardHelper.FLIGHT);
        }
        var cursor=sp.containerMenu.getCarried();
        if(found==null && f.matches(cursor))found=cursor;
        if(found==null){clear(sp);return;}
        f.source=found;
        int age=f.age(sp);
        if(f.returning){
            if(age==GRAB)sound(sp,SoundEvents.CHAIN_PLACE,.65f,.72f);
            if(age==CAPTURE)sound(sp,SoundEvents.CHORUS_FRUIT_TELEPORT,.66f,1.22f);
            if(age>=END){
                ItemStack next=f.next;
                clear(sp);
                if(next!=null)summon(sp,next);
            }
        } else {
            if(age==RIP)sound(sp,SoundEvents.TRIDENT_RIPTIDE_1,.65f,1.34f);
            if(age==RIP+8)sound(sp,SoundEvents.AMETHYST_BLOCK_CHIME,.9f,1.56f);
        }
    }

    @SubscribeEvent public static void track(PlayerEvent.StartTracking e){
        if(e.getEntity() instanceof ServerPlayer viewer && e.getTarget() instanceof ServerPlayer owner)
            ModNetwork.sendToPlayer(viewer,snapshot(owner));
    }
    @SubscribeEvent public static void untrack(PlayerEvent.StopTracking e){
        if(e.getEntity() instanceof ServerPlayer viewer && e.getTarget() instanceof ServerPlayer owner && viewer!=owner)
            ModNetwork.sendToPlayer(viewer,S2CCompanionPacket.clear(owner.getUUID()));
    }
    @SubscribeEvent public static void travel(PlayerEvent.PlayerChangedDimensionEvent e){
        if(e.getEntity() instanceof ServerPlayer sp){
            choices.remove(sp.getUUID());
            ModNetwork.sendToTrackingAndSelf(sp,snapshot(sp));
        }
    }
    @SubscribeEvent public static void death(LivingDeathEvent e){
        if(e.getEntity() instanceof ServerPlayer sp){choices.remove(sp.getUUID());clear(sp);}
    }
    @SubscribeEvent public static void logout(PlayerEvent.PlayerLoggedOutEvent e){
        if(e.getEntity() instanceof ServerPlayer sp){choices.remove(sp.getUUID());clear(sp);}
    }
    @SubscribeEvent public static void stop(ServerStoppedEvent e){choices.clear();active.clear();}
}
