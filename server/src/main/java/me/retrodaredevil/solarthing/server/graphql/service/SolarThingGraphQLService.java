package me.retrodaredevil.solarthing.server.graphql.service;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonPropertyDescription;
import io.leangen.graphql.annotations.GraphQLArgument;
import io.leangen.graphql.annotations.GraphQLQuery;
import io.leangen.graphql.annotations.types.GraphQLType;
import me.retrodaredevil.solarthing.SolarThingConstants;
import me.retrodaredevil.solarthing.misc.device.CpuTemperaturePacket;
import me.retrodaredevil.solarthing.misc.weather.TemperaturePacket;
import me.retrodaredevil.solarthing.packets.BitmaskMode;
import me.retrodaredevil.solarthing.packets.Modes;
import me.retrodaredevil.solarthing.packets.Packet;
import me.retrodaredevil.solarthing.packets.collection.FragmentedPacketGroup;
import me.retrodaredevil.solarthing.packets.collection.InstancePacketGroup;
import me.retrodaredevil.solarthing.packets.collection.PacketGroups;
import me.retrodaredevil.solarthing.packets.identification.Identifiable;
import me.retrodaredevil.solarthing.server.graphql.SimpleQueryHandler;
import me.retrodaredevil.solarthing.server.graphql.packets.FragmentFilter;
import me.retrodaredevil.solarthing.server.graphql.packets.IdentifierFilter;
import me.retrodaredevil.solarthing.server.graphql.packets.PacketFilter;
import me.retrodaredevil.solarthing.server.graphql.packets.PacketFilterMultiplexer;
import me.retrodaredevil.solarthing.server.graphql.packets.UnknownChangePacketsFilter;
import me.retrodaredevil.solarthing.server.graphql.packets.nodes.DataNode;
import me.retrodaredevil.solarthing.server.graphql.packets.nodes.PacketNode;
import me.retrodaredevil.solarthing.server.graphql.packets.nodes.SimpleNode;
import me.retrodaredevil.solarthing.solar.BatteryUtil;
import me.retrodaredevil.solarthing.solar.common.*;
import me.retrodaredevil.solarthing.solar.outback.command.MateCommand;
import me.retrodaredevil.solarthing.solar.outback.command.packets.SuccessMateCommandPacket;
import me.retrodaredevil.solarthing.solar.outback.fx.ACMode;
import me.retrodaredevil.solarthing.solar.outback.fx.FXStatusPacket;
import me.retrodaredevil.solarthing.solar.outback.fx.OperationalMode;
import me.retrodaredevil.solarthing.solar.outback.fx.event.FXACModeChangePacket;
import me.retrodaredevil.solarthing.solar.outback.fx.event.FXAuxStateChangePacket;
import me.retrodaredevil.solarthing.solar.outback.fx.event.FXOperationalModeChangePacket;
import me.retrodaredevil.solarthing.solar.outback.fx.extra.DailyFXPacket;
import me.retrodaredevil.solarthing.solar.outback.fx.meta.FXChargingTemperatureAdjustPacket;
import me.retrodaredevil.solarthing.solar.outback.mx.MXStatusPacket;
import me.retrodaredevil.solarthing.solar.outback.mx.event.MXAuxModeChangePacket;
import me.retrodaredevil.solarthing.solar.outback.mx.event.MXChargerModeChangePacket;
import me.retrodaredevil.solarthing.solar.outback.mx.event.MXRawDayEndPacket;
import me.retrodaredevil.solarthing.solar.pzem.PzemShuntStatusPacket;
import me.retrodaredevil.solarthing.solar.renogy.rover.RoverStatusPacket;
import me.retrodaredevil.solarthing.solar.renogy.rover.event.RoverChargingStateChangePacket;
import me.retrodaredevil.solarthing.solar.tracer.TracerStatusPacket;
import me.retrodaredevil.solarthing.type.closed.meta.BasicMetaPacket;
import me.retrodaredevil.solarthing.type.closed.meta.MetaDatabase;
import me.retrodaredevil.solarthing.type.closed.meta.TargetMetaPacket;
import me.retrodaredevil.solarthing.type.closed.meta.TargetedMetaPacket;
import me.retrodaredevil.solarthing.type.closed.meta.TargetedMetaPacketType;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

import java.time.InstantSource;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

import static me.retrodaredevil.solarthing.server.graphql.service.SchemaConstants.*;

@GraphQLType
@NullMarked
public class SolarThingGraphQLService {

	private final InstantSource instantSource;
	private final SimpleQueryHandler simpleQueryHandler;

	public SolarThingGraphQLService(InstantSource instantSource, SimpleQueryHandler simpleQueryHandler) {
		this.instantSource = instantSource;
		this.simpleQueryHandler = simpleQueryHandler;
	}


	@GraphQLQuery(description = "Query status packets in the specified time range.")
	public SolarThingStatusQuery queryStatus(
			@GraphQLArgument(name = "from", description = DESCRIPTION_FROM) long from, @GraphQLArgument(name = "to", description = DESCRIPTION_TO) long to,
			@GraphQLArgument(name = "sourceId", description = DESCRIPTION_OPTIONAL_SOURCE) @Nullable String sourceId,
			@GraphQLArgument(name = "fragmentId", description = DESCRIPTION_OPTIONAL_FRAGMENT_ID) @Nullable Integer fragmentId
	){
		List<? extends InstancePacketGroup> packets = simpleQueryHandler.queryStatus(from, to, sourceId, fragmentId);
		return new SolarThingStatusQuery(new BasicPacketGetter(packets, PacketFilter.KEEP_ALL), simpleQueryHandler.sortPackets(packets, sourceId), simpleQueryHandler);
	}
	@GraphQLQuery(description = "Queries status packets in the specified time range while only including the specified identifier in the specified fragment")
	public SolarThingStatusQuery queryStatusIdentifier(
			@GraphQLArgument(name = "from", description = DESCRIPTION_FROM) long from, @GraphQLArgument(name = "to", description = DESCRIPTION_TO) long to,
			@GraphQLArgument(name = "fragmentId", description = DESCRIPTION_REQUIRED_FRAGMENT_ID) int fragmentId,
			@GraphQLArgument(name = "identifier") String identifierRepresentation,
			@GraphQLArgument(name = "acceptSupplementary", defaultValue = "true") boolean acceptSupplementary
	) {
		// null source ID because each fragment ID is unique, even over multiple sources
		List<? extends InstancePacketGroup> packets = simpleQueryHandler.queryStatus(from, to, null, fragmentId);
		return new SolarThingStatusQuery(
				new BasicPacketGetter(packets, new IdentifierFilter(identifierRepresentation, acceptSupplementary)),
				simpleQueryHandler.sortPackets(packets, null),
				simpleQueryHandler
		);
	}

	@GraphQLQuery(description = "Query the latest collection of status packets on or before the 'to' timestamp.")
	public SolarThingStatusQuery queryStatusLastNow(
			@GraphQLArgument(name = "sourceId", description = DESCRIPTION_OPTIONAL_SOURCE) @Nullable String sourceId,
			@GraphQLArgument(name = "fragmentId", description = DESCRIPTION_OPTIONAL_FRAGMENT_ID) @Nullable Integer fragmentId,
			@GraphQLArgument(name = "reversed", defaultValue = "false", description = "If set to true, the returned list will be reversed. Useful to set to true if you want the very latest packet to be first.") boolean reversed) {
		return queryStatusLast(instantSource.millis(), sourceId, fragmentId, reversed);
	}

	@GraphQLQuery(description = "Query the latest collection of status packets on or before the 'to' timestamp.")
	public SolarThingStatusQuery queryStatusLast(
			@GraphQLArgument(name = "to", description = DESCRIPTION_TO) long to,
			@GraphQLArgument(name = "sourceId", description = DESCRIPTION_OPTIONAL_SOURCE) @Nullable String sourceId,
			@GraphQLArgument(name = "fragmentId", description = DESCRIPTION_OPTIONAL_FRAGMENT_ID) @Nullable Integer fragmentId,
			@GraphQLArgument(name = "reversed", defaultValue = "false", description = "If set to true, the returned list will be reversed. Useful to set to true if you want the very latest packet to be first.") boolean reversed){
		List<? extends InstancePacketGroup> packets = simpleQueryHandler.queryStatus(to - SolarThingConstants.LATEST_PACKETS_DURATION.toMillis(), to, sourceId, fragmentId);
		List<InstancePacketGroup> lastPackets = new ArrayList<>();
		for(List<InstancePacketGroup> packetGroups : PacketGroups.mapFragments(packets).values()) {
			lastPackets.add(packetGroups.getLast());
		}
		List<? extends FragmentedPacketGroup> sortedPackets = simpleQueryHandler.sortPackets(lastPackets, sourceId);
		return new SolarThingStatusQuery(
				new ReversedPacketGetter(new LastPacketGetter(packets, PacketFilter.KEEP_ALL), reversed),
				sortedPackets.isEmpty() ? Collections.emptyList() : Collections.singletonList(sortedPackets.getLast()),
				simpleQueryHandler
		);
	}
	@GraphQLQuery
	public SolarThingEventQuery queryEvent(
			@GraphQLArgument(name = "from", description = DESCRIPTION_FROM) long from, @GraphQLArgument(name = "to", description = DESCRIPTION_TO) long to,
			@GraphQLArgument(name = "sourceId", description = DESCRIPTION_OPTIONAL_SOURCE) @Nullable String sourceId,
			@GraphQLArgument(name = "fragmentId", description = DESCRIPTION_OPTIONAL_FRAGMENT_ID) @Nullable Integer fragmentId,
			@GraphQLArgument(name = "includeUnknownChangePackets", defaultValue = "false", description = DESCRIPTION_INCLUDE_UNKNOWN_CHANGE) boolean includeUnknownChangePackets
	) {
		return new SolarThingEventQuery(new BasicPacketGetter(simpleQueryHandler.queryEvent(from, to, sourceId, fragmentId), new UnknownChangePacketsFilter(includeUnknownChangePackets)));
	}
	@GraphQLQuery(description = "Queries events in the specified time range while only including the specified identifier in the specified fragment")
	public SolarThingEventQuery queryEventIdentifier(
			@GraphQLArgument(name = "from", description = DESCRIPTION_FROM) long from, @GraphQLArgument(name = "to", description = DESCRIPTION_TO) long to,
			@GraphQLArgument(name = "fragmentId", description = DESCRIPTION_REQUIRED_FRAGMENT_ID) int fragmentId,
			@GraphQLArgument(name = "identifier") String identifierRepresentation,
			@GraphQLArgument(name = "includeUnknownChangePackets", defaultValue = "false", description = DESCRIPTION_INCLUDE_UNKNOWN_CHANGE) boolean includeUnknownChangePackets,
			@GraphQLArgument(name = "acceptSupplementary", defaultValue = "true") boolean acceptSupplementary
	) {
		return new SolarThingEventQuery(new BasicPacketGetter(
				simpleQueryHandler.queryEvent(from, to, null, fragmentId), // null source ID because each fragment ID is unique, even over multiple sources
				new PacketFilterMultiplexer(Arrays.asList(new IdentifierFilter(identifierRepresentation, acceptSupplementary), new UnknownChangePacketsFilter(includeUnknownChangePackets)))
		));
	}
	@Deprecated(forRemoval = true)
	@GraphQLQuery(description = "Queries events in the specified time range while only including the specified fragment. Deprecated: Use queryEvent instead")
	public SolarThingEventQuery queryEventFragment(
			@GraphQLArgument(name = "from", description = DESCRIPTION_FROM) long from, @GraphQLArgument(name = "to", description = DESCRIPTION_TO) long to,
			@GraphQLArgument(name = "fragmentId", description = DESCRIPTION_REQUIRED_FRAGMENT_ID) int fragmentId,
			@GraphQLArgument(name = "includeUnknownChangePackets", defaultValue = "false", description = DESCRIPTION_INCLUDE_UNKNOWN_CHANGE) boolean includeUnknownChangePackets
	) {
		return new SolarThingEventQuery(new BasicPacketGetter(
				simpleQueryHandler.queryEvent(from, to, null, null), // pass null as a fragmentId here because this is deprecated and might as well not change anything until this is removed
				new PacketFilterMultiplexer(Arrays.asList(new FragmentFilter(fragmentId), new UnknownChangePacketsFilter(includeUnknownChangePackets)))
		));
	}
	public static class SolarThingStatusQuery {
		private final PacketGetter packetGetter;
		private final List<? extends FragmentedPacketGroup> sortedPackets;
		private final SimpleQueryHandler simpleQueryHandler;

		public SolarThingStatusQuery(PacketGetter packetGetter, List<? extends FragmentedPacketGroup> sortedPackets, SimpleQueryHandler simpleQueryHandler) {
			this.packetGetter = packetGetter;
			this.sortedPackets = sortedPackets;
			this.simpleQueryHandler = simpleQueryHandler;
		}

		@GraphQLQuery
		public List<PacketNode<BatteryVoltage>> batteryVoltage() {
			return packetGetter.getPackets(BatteryVoltage.class);
		}
		@GraphQLQuery
		public List<PacketNode<FXStatusPacket>> fxStatus() {
			return packetGetter.getPackets(FXStatusPacket.class);
		}
		@GraphQLQuery
		public List<PacketNode<MXStatusPacket>> mxStatus() {
			return packetGetter.getPackets(MXStatusPacket.class);
		}
		@GraphQLQuery
		public List<PacketNode<DailyFXPacket>> fxDaily() {
			return packetGetter.getPackets(DailyFXPacket.class);
		}
		@GraphQLQuery
		public List<PacketNode<RoverStatusPacket>> roverStatus() {
			return packetGetter.getPackets(RoverStatusPacket.class);
		}
		@GraphQLQuery
		public List<PacketNode<TracerStatusPacket>> tracerStatus() {
			return packetGetter.getPackets(TracerStatusPacket.class);
		}
		@GraphQLQuery
		public List<PacketNode<SolarDevice>> solarDevice() {
			return packetGetter.getPackets(SolarDevice.class);
		}
		@GraphQLQuery
		public List<PacketNode<PVCurrentAndVoltage>> solar() {
			return packetGetter.getPackets(PVCurrentAndVoltage.class);
		}
		@GraphQLQuery
		public List<PacketNode<BasicChargeController>> chargeController() {
			return packetGetter.getPackets(BasicChargeController.class);
		}
		@GraphQLQuery
		public List<PacketNode<DailyChargeController>> dailyChargeController() {
			return packetGetter.getPackets(DailyChargeController.class);
		}
		@GraphQLQuery
		public List<PacketNode<CpuTemperaturePacket>> cpuTemperature() {
			return packetGetter.getPackets(CpuTemperaturePacket.class);
		}
		@GraphQLQuery
		public List<PacketNode<TemperaturePacket>> temperature() {
			// TODO the filtering of packets should not be based on POSSIBLE_BAD_VALUES, but should instead be based on sudden spikes in the data
			List<PacketNode<TemperaturePacket>> packetNodes = packetGetter.getPackets(TemperaturePacket.class);
			packetNodes.removeIf(node -> TemperaturePacket.POSSIBLE_BAD_VALUES.contains(node.getPacket().getTemperatureCelsius()));
			return packetNodes;
		}
		@GraphQLQuery
		public List<PacketNode<PzemShuntStatusPacket>> pzemShuntStatus() {
			return packetGetter.getPackets(PzemShuntStatusPacket.class);
		}
		@GraphQLQuery
		public List<PacketNode<DualTemperature>> dualTemperature() {
			return packetGetter.getPackets(DualTemperature.class);
		}


		@GraphQLQuery
		public List<DataNode<Float>> batteryVoltageTemperatureCompensated() {
			MetaDatabase metaDatabase = simpleQueryHandler.queryMeta();
			FXChargingTemperatureAdjustPacket fxChargingTemperatureAdjustPacket = null;
			// Depending on the date, there could be different configurations. So, this just gets the date of the last packet
			long currentConfigurationDateMillis = sortedPackets.getLast().getDateMillis();
			for (BasicMetaPacket basicMetaPacket : metaDatabase.getMeta(currentConfigurationDateMillis)) {
				if (basicMetaPacket instanceof TargetMetaPacket targetMetaPacket) {
					for (TargetedMetaPacket targetedMetaPacket : targetMetaPacket.getPackets()) {
						if (targetedMetaPacket.getPacketType() == TargetedMetaPacketType.FX_CHARGING_TEMPERATURE_ADJUST) {
							fxChargingTemperatureAdjustPacket = (FXChargingTemperatureAdjustPacket) targetedMetaPacket;
							break; // just use the first one, we don't care which fragment it belongs to
						}
					}
				}
			}

			List<DataNode<Float>> r = new ArrayList<>();
			for (FragmentedPacketGroup packetGroup : sortedPackets) {
				Number batteryTemperatureCelsius = null;
				for (Packet packet : packetGroup.getPackets()) {
					if (packet instanceof BatteryTemperature batteryTemperature) {
						batteryTemperatureCelsius = batteryTemperature.getBatteryTemperatureCelsius();
						if (packet instanceof TracerStatusPacket) {
							break; // prefer tracer temperature as it is more precise
						}
					}
				}
				if (batteryTemperatureCelsius == null) {
					continue;
				}
				int temperatureCelsius = Math.round(batteryTemperatureCelsius.floatValue()) + (fxChargingTemperatureAdjustPacket == null ? 0 : fxChargingTemperatureAdjustPacket.getTemperatureAdjustCelsius());
				for (Packet packet : packetGroup.getPackets()) {
					if (packet instanceof BatteryVoltage batteryVoltagePacket) {
						int fragmentId = packetGroup.getFragmentId(packet);
						float batteryVoltage = batteryVoltagePacket.getBatteryVoltage();
						float compensated = BatteryUtil.getOutbackCompensatedBatteryVoltage(batteryVoltage, temperatureCelsius);
						long dateMillis = packetGroup.getDateMillisOrKnown(packet);
						r.add(new DataNode<>(compensated, batteryVoltagePacket, dateMillis, packetGroup.getSourceId(packet), fragmentId));
					}
				}
			}
			return r;
		}
		@GraphQLQuery
		public List<SimpleNode<Float>> batteryVoltageAverage() {
			List<SimpleNode<Float>> r = new ArrayList<>();
			for (FragmentedPacketGroup packetGroup : sortedPackets) {
				float sum = 0;
				int count = 0;
				for (Packet packet : packetGroup.getPackets()) {
					if (packet instanceof BatteryVoltage batteryVoltagePacket) {
						float batteryVoltage = batteryVoltagePacket.getBatteryVoltage();
						sum += batteryVoltage;
						count++;
					}
				}
				if (count > 0) {
					r.add(new SimpleNode<>(sum / count, packetGroup.getDateMillis()));
				}
			}
			return r;
		}
		@GraphQLQuery
		public List<SimpleNode<FlatData>> flatData() {
			List<SimpleNode<FlatData>> r = new ArrayList<>();
			for (FragmentedPacketGroup packetGroup : sortedPackets) {
				List<SolarDevice> solarDevice = new ArrayList<>();
				List<BatteryVoltage> batteryVoltage = new ArrayList<>();
				List<FXStatusPacket> fx = new ArrayList<>();
				List<BasicChargeController> chargeController = new ArrayList<>();
				List<ErrorReporter> errorReporter = new ArrayList<>();
				for (Packet packet : packetGroup.getPackets()) {
					if (packet instanceof SolarDevice device) {
						solarDevice.add(device);
					}
					if (packet instanceof BatteryVoltage voltage) {
						batteryVoltage.add(voltage);
					}
					if (packet instanceof FXStatusPacket fxStatusPacket) {
						fx.add(fxStatusPacket);
					}
					if (packet instanceof BasicChargeController controller) {
						chargeController.add(controller);
					}
					if (packet instanceof ErrorReporter reporter) {
						errorReporter.add(reporter);
					}
				}
				FlatData flatData = new FlatData(solarDevice, batteryVoltage, fx, chargeController, errorReporter);
				r.add(new SimpleNode<>(flatData, packetGroup.getDateMillis()));
			}
			return r;
		}
	}

	/**
	 * @return The name that should be used when a device may not be present in a string
	 */
	private static String optionalName(Identifiable device) {
		String name = device.getIdentityInfo().getShortName();
		if (device.getIdentityInfo().isSuffixMeaningful()) {
			name += " " + device.getIdentityInfo().getSuffix();
		}
		return name;
	}
	public static class FlatDataFX {
		private final List<FXStatusPacket> fx;

		public FlatDataFX(List<FXStatusPacket> fx) {
			this.fx = fx;
			if (fx.isEmpty()) {
				throw new IllegalArgumentException();
			}
		}

		//		private final @NotNull ACMode acMode;
		@JsonProperty("loadWattage")
		public float getLoadWattage() {
			float total = 0.0f;
			for (FXStatusPacket device : fx) {
				total += device.getInverterWattage();
			}
			return total;
		}
		@JsonPropertyDescription("The buy wattage from the AC being used by the FX(s)")
		@JsonProperty("acBuyWattage")
		public float getACBuyWattage() {
			float total = 0.0f;
			for (FXStatusPacket device : fx) {
				total += device.getBuyWattage();
			}
			return total;
		}
		@JsonPropertyDescription("The charging wattage from the AC being used by the FX(s)")
		@JsonProperty("acChargeWattage")
		public float getACChargeWattage() {
			float total = 0.0f;
			for (FXStatusPacket device : fx) {
				total += device.getChargerWattage();
			}
			return total;
		}
		@JsonProperty("acMode")
		public ACMode getACMode() {
			return fx.getFirst().getACMode();
		}
		@JsonProperty("miscModesString")
		public String getMiscModesString() {
			StringBuilder result = new StringBuilder();
			for (FXStatusPacket device : fx) {
				String miscModes = device.getMiscModesString();
				if (!miscModes.isEmpty()) {
					String name = optionalName(device);
					result.append("(").append(name).append(")").append(miscModes);
				}
			}
			return result.toString();
		}
		@JsonPropertyDescription("Returns the warnings if there are any, empty string if no errors. Errors are formatted with device first, then error description")
		@JsonProperty("warningsString")
		public String getWarningsString() {
			StringBuilder result = new StringBuilder();
			for (FXStatusPacket device : fx) {
				List<BitmaskMode> errors = new ArrayList<>(device.getWarningModes());
				if (!errors.isEmpty()) {
					String name = optionalName(device);
					String errorsString = Modes.toString(errors);
					result.append("(").append(name).append(")").append(errorsString);
				}
			}
			return result.toString();
		}
	}
	public static class FlatDataChargeController {
		private final List<BasicChargeController> chargeController;

		public FlatDataChargeController(List<BasicChargeController> chargeController) {
			this.chargeController = chargeController;
			if (chargeController.isEmpty()) {
				throw new IllegalArgumentException();
			}
		}
		@JsonProperty("pvWattage")
		public float getPVWattage() {
			float total = 0.0f;
			for (BasicChargeController device : chargeController) {
				total += device.getPVWattage().floatValue();
			}
			return total;
		}
		@JsonProperty("chargerWattage")
		public float getChargerWattage() {
			float total = 0.0f;
			for (BasicChargeController device : chargeController) {
				total += device.getChargingPower().floatValue();
			}
			return total;
		}
	}
	public static class FlatData {
		private final List<SolarDevice> solarDevice;
		private final List<BatteryVoltage> batteryVoltage;
		private final List<FXStatusPacket> fx;
		private final List<BasicChargeController> chargeController;
		private final List<ErrorReporter> errorReporter;

		public FlatData(List<SolarDevice> solarDevice, List<BatteryVoltage> batteryVoltage, List<FXStatusPacket> fx, List<BasicChargeController> chargeController, List<ErrorReporter> errorReporter) {
			this.solarDevice = solarDevice;
			this.batteryVoltage = batteryVoltage;
			this.fx = fx;
			this.chargeController = chargeController;
			this.errorReporter = errorReporter;
		}

		@JsonProperty("fx")
		public @Nullable FlatDataFX fx() {
			if (fx.isEmpty()) {
				return null;
			}
			return new FlatDataFX(fx);
		}
		@JsonProperty("chargeController")
		public @Nullable FlatDataChargeController chargeController() {
			if (chargeController.isEmpty()) {
				return null;
			}
			return new FlatDataChargeController(chargeController);
		}

		@JsonProperty("batteryVoltage")
		public @Nullable Float getBatteryVoltage() {
			// default to prefer first FX battery voltage;
			BatteryVoltage device = fx.isEmpty() ? null : fx.getFirst();
			if (device == null) {
				device = batteryVoltage.isEmpty() ? null : batteryVoltage.getFirst();
			}
			if (device == null) {
				return null;
			}
			return device.getBatteryVoltage();
		}
		@JsonPropertyDescription("Returns a comma separated string of the names of connected devices")
		@JsonProperty("deviceInfoString")
		public String getDeviceInfoString() {
			return solarDevice.stream().map(device -> device.getIdentityInfo().getDisplayName()).collect(Collectors.joining(", "));
		}
		@JsonPropertyDescription("Returns a string representing the operating modes of all the devices")
		@JsonProperty("operatingModeString")
		public String getOperatingModeString() {
			StringBuilder result = new StringBuilder();
			for (SolarDevice device : solarDevice) {
				String name = device.getIdentityInfo().getShortName();
				String modeName = device.getSolarMode().getSolarModeType().getModeName();
				if (result.length() > 0) {
					result.append(',');
				}
				result.append("(").append(name).append(")").append(modeName);
			}
			return result.toString();
		}
		@JsonPropertyDescription("Returns the errors if there are any, empty string if no errors. Errors are formatted with device first, then error description")
		@JsonProperty("errorsString")
		public String getErrorsString() {
			StringBuilder result = new StringBuilder();
			for (ErrorReporter device : errorReporter) {
				List<BitmaskMode> errors = new ArrayList<>(device.getErrorModes());
				if (!errors.isEmpty()) {
					String name = device.getIdentityInfo().getShortName();
					String errorsString = Modes.toString(errors);
					result.append("(").append(name).append(")").append(errorsString);
				}
			}
			return result.toString();
		}
	}
	public static class SolarThingEventQuery {
		private final PacketGetter packetGetter;

		public SolarThingEventQuery(PacketGetter packetGetter) {
			this.packetGetter = packetGetter;
		}

		@GraphQLQuery
		public List<PacketNode<FXACModeChangePacket>> fxACModeChange() {
			return packetGetter.getPackets(FXACModeChangePacket.class);
		}
		@GraphQLQuery
		public List<PacketNode<FXOperationalModeChangePacket>> fxOperationalModeChange(
				@GraphQLArgument(name = "include") @Nullable List<OperationalMode> include,
				@GraphQLArgument(name = "exclude") @Nullable List<OperationalMode> exclude
		) {
			List<PacketNode<FXOperationalModeChangePacket>> r = packetGetter.getPackets(FXOperationalModeChangePacket.class);
			if (include != null) {
				r.removeIf(packetNode -> !include.contains(packetNode.getPacket().getOperationalMode()));
			} else if (exclude != null) {
				r.removeIf(packetNode -> exclude.contains(packetNode.getPacket().getOperationalMode()));
			}
			return r;
		}
		@GraphQLQuery
		public List<PacketNode<FXAuxStateChangePacket>> fxAuxStateChange() {
			return packetGetter.getPackets(FXAuxStateChangePacket.class);
		}
		@GraphQLQuery
		public List<PacketNode<MXAuxModeChangePacket>> mxAuxModeChange() {
			return packetGetter.getPackets(MXAuxModeChangePacket.class);
		}
		@GraphQLQuery
		public List<PacketNode<MXRawDayEndPacket>> mxRawDayEnd() {
			return packetGetter.getPackets(MXRawDayEndPacket.class);
		}
		@GraphQLQuery
		public List<PacketNode<MXChargerModeChangePacket>> mxChargerModeChange() {
			return packetGetter.getPackets(MXChargerModeChangePacket.class);
		}
		@GraphQLQuery
		public List<PacketNode<RoverChargingStateChangePacket>> roverChargingStateChange() {
			return packetGetter.getPackets(RoverChargingStateChangePacket.class);
		}
		@GraphQLQuery
		public List<PacketNode<SuccessMateCommandPacket>> mateCommand(
				@GraphQLArgument(name = "include") @Nullable List<MateCommand> include,
				@GraphQLArgument(name = "exclude") @Nullable List<MateCommand> exclude
		) {
			List<PacketNode<SuccessMateCommandPacket>> r = packetGetter.getPackets(SuccessMateCommandPacket.class);
			if (include != null) {
				r.removeIf(packetNode -> !include.contains(packetNode.getPacket().getCommand()));
			} else if (exclude != null) {
				r.removeIf(packetNode -> exclude.contains(packetNode.getPacket().getCommand()));
			}
			return r;
		}
	}

}
