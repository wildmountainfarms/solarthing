package me.retrodaredevil.solarthing.server.graphql.service;

import me.retrodaredevil.solarthing.server.graphql.packets.nodes.PacketNode;
import org.jspecify.annotations.NullMarked;

import java.util.Collections;
import java.util.List;

@NullMarked
public class ReversedPacketGetter implements PacketGetter {
	private final PacketGetter packetGetter;
	private final boolean reversed;

	ReversedPacketGetter(PacketGetter packetGetter, boolean reversed) {
		this.packetGetter = packetGetter;
		this.reversed = reversed;
	}

	@Override
	public <T> List<PacketNode<T>> getPackets(Class<T> clazz) {
		List<PacketNode<T>> r = packetGetter.getPackets(clazz);
		if (reversed) {
			Collections.reverse(r);
		}
		return r;
	}
}
