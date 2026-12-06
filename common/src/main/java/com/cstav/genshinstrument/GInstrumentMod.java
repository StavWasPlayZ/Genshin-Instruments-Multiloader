package com.cstav.genshinstrument;

import com.cstav.genshinstrument.block.ModBlockEntities;
import com.cstav.genshinstrument.block.ModBlocks;
import com.cstav.genshinstrument.criteria.ModCriteria;
import com.cstav.genshinstrument.event.ServerEvents;
import com.cstav.genshinstrument.item.GIItems;
import com.cstav.genshinstrument.networking.GIPacketHandler;
import com.cstav.genshinstrument.networking.buttonidentifier.DjemDjemDrumNoteIdentifier;
import com.cstav.genshinstrument.networking.buttonidentifier.GloriousDrumNoteIdentifier;
import com.cstav.genshinstrument.networking.buttonidentifier.NoteButtonIdentifiers;
import com.cstav.genshinstrument.networking.buttonidentifier.NoteGridButtonIdentifier;
import com.cstav.genshinstrument.sound.GISounds;
import net.minecraft.resources.ResourceLocation;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * The main class of the Genshin Instruments mod
 *
 * @author StavWasPlayZ
 */
public class GInstrumentMod {
	public static final String MODID = "genshinstrument";
	public static final Logger LOGGER = LoggerFactory.getLogger(MODID);

	/**
	 * @return A resource location under GI's namespace
	 */
	public static ResourceLocation loc(final String path) {
		return ResourceLocation.fromNamespaceAndPath(MODID, path);
	}

	public static void init() {
		GIPacketHandler.register();
		NoteButtonIdentifiers.register(
			NoteGridButtonIdentifier.class,
			GloriousDrumNoteIdentifier.class,
			DjemDjemDrumNoteIdentifier.class
		);

		ModCriteria.register();
		ServerEvents.register();
		
		GISounds.load();
		

		ModBlocks.load();
		ModBlockEntities.load();

		GICreativeModeTabs.load();
		GIItems.load();
	}
	
}