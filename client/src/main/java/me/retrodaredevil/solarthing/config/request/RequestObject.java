package me.retrodaredevil.solarthing.config.request;

import me.retrodaredevil.solarthing.packets.handling.PacketListReceiver;
import org.jspecify.annotations.NullMarked;

import java.time.Clock;

/**
 * Simple class to group data that is needed by {@link DataRequester}s.
 */
@NullMarked
public record RequestObject(PacketListReceiver eventPacketReceiver, Clock clock) {


}
