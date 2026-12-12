package me.retrodaredevil.solarthing.server.graphql.service;

import me.retrodaredevil.solarthing.packets.collection.InstancePacketGroup;
import me.retrodaredevil.solarthing.packets.collection.PacketGroups;
import me.retrodaredevil.solarthing.server.graphql.packets.PacketFilter;
import me.retrodaredevil.solarthing.server.graphql.packets.PacketUtil;
import me.retrodaredevil.solarthing.server.graphql.packets.nodes.PacketNode;
import org.jspecify.annotations.NullMarked;

import java.util.ArrayList;
import java.util.List;

import static java.util.Objects.requireNonNull;

@NullMarked
public class LastPacketGetter implements PacketGetter {
	private final List<? extends InstancePacketGroup> packets;
	private final PacketFilter packetFilter;

	public LastPacketGetter(List<? extends InstancePacketGroup> packets, PacketFilter packetFilter) {
		this.packets = requireNonNull(packets);
		this.packetFilter = requireNonNull(packetFilter);
	}
	@Override
	public <T> List<PacketNode<T>> getPackets(Class<T> clazz) {
		List<InstancePacketGroup> lastPackets = new ArrayList<>();
		for(List<InstancePacketGroup> packetGroups : PacketGroups.mapFragments(packets).values()) {
			packetGroups.stream()
					.filter(packetGroup -> packetGroup.getPackets().stream().anyMatch(clazz::isInstance))
					.reduce((first, second) -> second) // get the last element of the stream
					.ifPresent(lastPackets::add);
		}
		return PacketUtil.convertPackets(lastPackets, clazz, packetFilter);
	}
}
