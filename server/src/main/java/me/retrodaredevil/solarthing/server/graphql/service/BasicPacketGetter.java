package me.retrodaredevil.solarthing.server.graphql.service;

import me.retrodaredevil.solarthing.server.graphql.packets.PacketFilter;
import me.retrodaredevil.solarthing.server.graphql.packets.nodes.PacketNode;
import me.retrodaredevil.solarthing.server.graphql.packets.PacketUtil;
import me.retrodaredevil.solarthing.packets.collection.FragmentedPacketGroup;
import org.jspecify.annotations.NullMarked;

import java.util.List;

import static java.util.Objects.requireNonNull;

@NullMarked
public class BasicPacketGetter implements PacketGetter {
	private final List<? extends FragmentedPacketGroup> packets;
	private final PacketFilter packetFilter;

	public BasicPacketGetter(List<? extends FragmentedPacketGroup> packets, PacketFilter packetFilter) {
		this.packets = requireNonNull(packets);
		this.packetFilter = requireNonNull(packetFilter);
	}
	@Override
	public <T> List<PacketNode<T>> getPackets(Class<T> clazz) {
		return PacketUtil.convertPackets(packets, clazz, packetFilter);
	}
}
