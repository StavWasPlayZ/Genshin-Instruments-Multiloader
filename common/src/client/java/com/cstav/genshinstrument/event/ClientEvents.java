package com.cstav.genshinstrument.event;

import com.cstav.genshinstrument.client.InstrumentArmPoses;
import com.cstav.genshinstrument.client.config.ModClientConfigs;
import com.cstav.genshinstrument.client.gui.screen.instrument.partial.IHeldInstrumentScreen;
import com.cstav.genshinstrument.client.gui.screen.instrument.partial.InstrumentScreen;
import com.cstav.genshinstrument.client.gui.screen.options.instrument.partial.SoundTypeOptionsScreen;
import com.cstav.genshinstrument.client.midi.MidiController;
import com.cstav.genshinstrument.event.HeldNoteSoundPlayedEvent.HeldNoteSoundPlayedEventArgs;
import com.cstav.genshinstrument.event.InstrumentOpenStateChangedEvent.InstrumentOpenStateChangedEventArgs;
import com.cstav.genshinstrument.event.InstrumentPlayedEvent.InstrumentPlayedEventArgs;
import com.cstav.genshinstrument.event.MidiEvent.MidiEventArgs;
import com.cstav.genshinstrument.event.PosePlayerArmEvent.PosePlayerArmEventArgs;
import com.cstav.genshinstrument.networking.packet.instrument.util.HeldSoundPhase;
import com.cstav.genshinstrument.sound.NoteSound;
import com.cstav.genshinstrument.sound.held.HeldNoteSoundInstance;
import com.cstav.genshinstrument.sound.held.HeldNoteSounds;
import com.cstav.genshinstrument.sound.held.InitiatorID;
import com.cstav.genshinstrument.util.InstrumentEntityData;
import dev.architectury.event.EventResult;
import dev.architectury.event.events.client.ClientLifecycleEvent;
import dev.architectury.event.events.client.ClientPlayerEvent;
import dev.architectury.event.events.client.ClientTickEvent;
import dev.architectury.event.events.common.LifecycleEvent;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;

import java.util.Collection;
import java.util.Optional;

@Environment(EnvType.CLIENT)
public abstract class ClientEvents {

    private static final Minecraft MINECRAFT = Minecraft.getInstance();

    
    public static void register() {
        InstrumentPlayedEvent.EVENT.register(ClientEvents::onInstrumentPlayed);
        HeldNoteSoundPlayedEvent.EVENT.register(ClientEvents::onHeldNoteSound);
        PosePlayerArmEvent.EVENT.register(ClientEvents::posePlayerArmEvent);
        MidiEvent.EVENT.register(ClientEvents::onMidiEvent);
        InstrumentOpenStateChangedEvent.EVENT.register(ClientEvents::onOpenStateChanged);

        ClientTickEvent.CLIENT_PRE.register(ClientEvents::onClientTick);
        // Server level unload covers singleplayer, player quit covers leaving a remote server
        LifecycleEvent.SERVER_LEVEL_UNLOAD.register((level) -> onLevelUnload());
        ClientPlayerEvent.CLIENT_PLAYER_QUIT.register((player) -> onLevelUnload());
        ClientLifecycleEvent.CLIENT_STOPPING.register((minecraft) -> onGameShutdown());
    }


    //#region Handle instrument arm pose

    @SuppressWarnings("resource")
    private static EventResult poseForBlockInstrument(PosePlayerArmEventArgs args, Player player) {
        final BlockPos pos = InstrumentEntityData.getBlockPos(player);
        if (pos == null)
            return EventResult.pass();

        final Block block = player.level().getBlockState(pos).getBlock();

        if (!InstrumentEntityData.isOpen(args.player()) || InstrumentEntityData.isItem(args.player()))
            return EventResult.pass();

        return InstrumentArmPoses.get(block.getClass())
            .map((pose) -> pose.onPosePlayerArm(args))
            .orElse(EventResult.pass());
    }
    private static EventResult poseForItemInstrument(PosePlayerArmEventArgs args, Player player) {
        final ItemStack instrumentItem = player.getItemInHand(InstrumentEntityData.getHand(player));
        if (instrumentItem == ItemStack.EMPTY)
            return EventResult.pass();

        if (!InstrumentEntityData.isOpen(args.player()) || !InstrumentEntityData.isItem(args.player()))
            return EventResult.pass();

        return InstrumentArmPoses.get(instrumentItem.getItem().getClass())
            .map((pose) -> pose.onPosePlayerArm(args))
            .orElse(EventResult.pass());
    }

    public static EventResult posePlayerArmEvent(final PosePlayerArmEventArgs args) {
        final Player player = args.player();
        if (!InstrumentEntityData.isOpen(player))
            return EventResult.pass();

        return InstrumentEntityData.isItem(player)
            ? poseForItemInstrument(args, player)
            : poseForBlockInstrument(args, player);
    }

    //#endregion

    //#region Shared Instrument Screen implementation
    // Responsible for closing the instrument screen when

    // an instrument item is missing from the player's hands
    public static void onClientTick(Minecraft mc) {
        InstrumentScreen.getCurrentScreen(mc).ifPresent(InstrumentScreen::handleAbruptClosing);
    }

    
    // Responsible for showing the notes other players play
    public static EventResult onInstrumentPlayed(final InstrumentPlayedEventArgs<?> args) {
        if (!validateSharedScreen(args))
            return EventResult.pass();
        if (!ModClientConfigs.SHARED_INSTRUMENT.get())
            return EventResult.pass();

        // Only show play notes in the local range
        if (MINECRAFT.player == null)
            return EventResult.pass();
        if (!args.soundMeta().pos().closerThan(MINECRAFT.player.blockPosition(), NoteSound.LOCAL_RANGE))
            return EventResult.pass();

        foreignPlayableInstrumentScreen(args)
            .ifPresent((screen) -> screen.foreignPlay(args));
        return EventResult.pass();
    }

    // Also shared screen impl
    // Handle separately because unlike in the above *initiate*
    // method, we want to release it - which for all we know, could be
    // blocks away for some reason.
    public static EventResult onHeldNoteSound(final HeldNoteSoundPlayedEventArgs args) {
        if (args.phase != HeldSoundPhase.RELEASE)
            return EventResult.pass();
        if (!validateSharedScreen(args))
            return EventResult.pass();

        foreignPlayableInstrumentScreen(args)
            .filter((screen) -> screen instanceof IHeldInstrumentScreen)
            .map((screen) -> (IHeldInstrumentScreen) screen)
            .ifPresent((screen) -> screen.releaseForeign(args));
        return EventResult.pass();
    }


    /**
     * @return Whether the provided instrument event is eligible
     * for a shared screen play event
     */
    @SuppressWarnings("resource")
    private static boolean validateSharedScreen(final InstrumentPlayedEventArgs<?> event) {
        if (!event.level().isClientSide)
            return false;
        if (!ModClientConfigs.SHARED_INSTRUMENT.get())
            return false;

        // Our own notes are already shown
        return event.entityInfo()
            .map((info) -> !info.entity.equals(MINECRAFT.player))
            .orElse(true);
    }
    /**
     * @return The current instrument screen (if present)
     * that matches the played sound described by the provided sound event.
     */
    private static Optional<InstrumentScreen> foreignPlayableInstrumentScreen(final InstrumentPlayedEventArgs<?> event) {
        return InstrumentScreen.getCurrentScreen(MINECRAFT)
            // Filter instruments that do not match the one we're on.
            // If the note identifier is empty, it matters not - as the check
            // will be performed on the sound itself, which is bound to be unique for every note.
            .filter((screen) ->
                event.soundMeta().noteIdentifier().isEmpty()
                || screen.getInstrumentId().equals(event.soundMeta().instrumentId())
            )
        ;
    }

    //#endregion


    public static void onLevelUnload() {
        HeldNoteSounds.releaseAll();
    }

    // Release the held notes of another player whose instrument closed for any reason
    // (closed screen, abrupt close, disconnect...).
    @SuppressWarnings("resource")
    public static void onOpenStateChanged(final InstrumentOpenStateChangedEventArgs args) {
        final Player player = args.player();

        if (args.isOpen())
            return;
        // Our own are released by our screen
        if (!player.level().isClientSide || player.equals(MINECRAFT.player))
            return;

        final Collection<HeldNoteSoundInstance> released = HeldNoteSounds.getUnique(
            HeldNoteSounds.release(InitiatorID.fromEntity(player))
        );

        // Shared screen: their notes would otherwise stay pressed
        if (!ModClientConfigs.SHARED_INSTRUMENT.get())
            return;

        InstrumentScreen.getCurrentScreen(MINECRAFT)
            .filter((screen) -> screen instanceof IHeldInstrumentScreen)
            .map((screen) -> (IHeldInstrumentScreen) screen)
            .ifPresent((screen) -> released.forEach(screen::releaseForeign));
    }

    
    // Subscribe active instruments to a MIDI event
    public static void onMidiEvent(final MidiEventArgs args) {
        InstrumentScreen.getCurrentScreen(Minecraft.getInstance())
            .filter(InstrumentScreen::isMidiInstrument)
            .ifPresent((instrument) -> instrument.midiReceiver.onMidi(args));
        
        SoundTypeOptionsScreen.onMidiReceivedEvent(args);
    }

    // Safely close MIDI streams upon game shutdown
    public static void onGameShutdown() {
        MidiController.unloadDevice();
    }

}
