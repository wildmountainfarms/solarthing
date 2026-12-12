package me.retrodaredevil.solarthing.server.graphql.packets;

import me.retrodaredevil.solarthing.server.graphql.packets.nodes.PacketNode;
import me.retrodaredevil.solarthing.packets.ChangePacket;
import org.jspecify.annotations.NullMarked;

@NullMarked
public class UnknownChangePacketsFilter implements PacketFilter {
	private final boolean includeUnknownChangePackets;

	public UnknownChangePacketsFilter(boolean includeUnknownChangePackets) {
		this.includeUnknownChangePackets = includeUnknownChangePackets;
	}
	public UnknownChangePacketsFilter() {
		this(false);
	}

	@Override
	public boolean keep(PacketNode<?> packetNode) {
		if (includeUnknownChangePackets) {
			return true;
		}
		Object packet = packetNode.getPacket();
		if (packet instanceof ChangePacket changePacket) {
			return !changePacket.isLastUnknown();
		}
		return true;
	}
}
