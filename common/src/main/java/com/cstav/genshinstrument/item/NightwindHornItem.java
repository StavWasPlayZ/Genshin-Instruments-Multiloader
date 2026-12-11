package com.cstav.genshinstrument.item;

import com.cstav.genshinstrument.networking.OpenInstrumentPacketSender;

public class NightwindHornItem extends WindInstrumentItem {

    public NightwindHornItem(OpenInstrumentPacketSender onOpenRequest) {
        super(onOpenRequest);
    }
    public NightwindHornItem(OpenInstrumentPacketSender onOpenRequest, Properties properties) {
        super(onOpenRequest, properties);
    }
    public NightwindHornItem() {
        super();
    }
    public NightwindHornItem(Properties properties) {
        super(properties);
    }
}