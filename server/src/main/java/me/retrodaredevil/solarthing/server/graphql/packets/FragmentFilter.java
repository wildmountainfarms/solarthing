package me.retrodaredevil.solarthing.server.graphql.packets;

import me.retrodaredevil.solarthing.server.graphql.packets.nodes.PacketNode;
import org.jspecify.annotations.NullMarked;

/**
 * @deprecated Should not be needed anymore as {@link me.retrodaredevil.solarthing.server.graphql.SimpleQueryHandler} accepts fragmentIds for most of its methods now.
 */
@Deprecated
@NullMarked
public class FragmentFilter implements PacketFilter {
	private final int fragmentId;

	public FragmentFilter(int fragmentId) {
		this.fragmentId = fragmentId;
	}

	@Override
	public boolean keep(PacketNode<?> packetNode) {
		return packetNode.getFragmentId() == fragmentId;
	}
}
