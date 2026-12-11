package com.cstav.genshinstrument.item;

import com.cstav.genshinstrument.networking.OpenInstrumentPacketSender;

public class WindInstrumentItem extends InstrumentItem {

    public WindInstrumentItem(OpenInstrumentPacketSender onOpenRequest) {
        super(onOpenRequest);
    }
    public WindInstrumentItem(OpenInstrumentPacketSender onOpenRequest, Properties properties) {
        super(onOpenRequest, properties);
    }
    public WindInstrumentItem() {
        super();
    }
    public WindInstrumentItem(Properties properties) {
        super(properties);
    }
}