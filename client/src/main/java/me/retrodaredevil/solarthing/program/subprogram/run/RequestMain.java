package me.retrodaredevil.solarthing.program.subprogram.run;

import me.retrodaredevil.solarthing.SolarThingConstants;
import me.retrodaredevil.solarthing.actions.command.EnvironmentUpdater;
import me.retrodaredevil.solarthing.actions.command.EnvironmentUpdaterMultiplexer;
import me.retrodaredevil.solarthing.analytics.AnalyticsManager;
import me.retrodaredevil.solarthing.analytics.RoverAnalyticsHandler;
import me.retrodaredevil.solarthing.commands.packets.status.AvailableCommandsListUpdater;
import me.retrodaredevil.solarthing.config.options.ProgramType;
import me.retrodaredevil.solarthing.config.options.RequestProgramOptions;
import me.retrodaredevil.solarthing.config.request.DataRequesterResult;
import me.retrodaredevil.solarthing.config.request.RequestObject;
import me.retrodaredevil.solarthing.misc.common.DataIdentifiablePacketListChecker;
import me.retrodaredevil.solarthing.packets.Packet;
import me.retrodaredevil.solarthing.packets.handling.PacketListReceiver;
import me.retrodaredevil.solarthing.packets.handling.PacketListReceiverMultiplexer;
import me.retrodaredevil.solarthing.program.receiver.RoverEventUpdaterListReceiver;
import me.retrodaredevil.solarthing.program.receiver.TracerEventUpdaterListReceiver;
import me.retrodaredevil.solarthing.solar.DaySummaryLogListReceiver;
import me.retrodaredevil.solarthing.util.TimeUtil;
import org.jspecify.annotations.NullMarked;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Clock;
import java.time.Duration;
import java.time.InstantSource;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

@NullMarked
public class RequestMain {
	private RequestMain() { throw new UnsupportedOperationException(); }

	private static final Logger LOGGER = LoggerFactory.getLogger(RequestMain.class);

	public static int startRequestProgram(InstantSource instantSource, RequestProgramOptions options, boolean isValidate) throws Exception {
		LOGGER.info(SolarThingConstants.SUMMARY_MARKER, "Beginning request program");
		AnalyticsManager analyticsManager = new AnalyticsManager(options.isAnalyticsEnabled());
		return startRequestProgram(instantSource, options, isValidate, analyticsManager, options.getPeriod(), options.getMinimumWait());
	}

	private static int startRequestProgram(InstantSource instantSource, RequestProgramOptions options, boolean isValidate, AnalyticsManager analyticsManager, Duration period, Duration minimumWait) throws Exception {
		// Note this is very similar to code in OutbackMateMain and could eventually be refactored
		Clock clock = instantSource.withZone(options.getZoneId());
		EnvironmentUpdater[] environmentUpdaterReference = new EnvironmentUpdater[1];
		PacketHandlerInit.Result handlersResult = PacketHandlerInit.initHandlers(
				clock,
				options,
				() -> environmentUpdaterReference[0],
				Collections.singleton(new RoverAnalyticsHandler(analyticsManager))
		);
		PacketListReceiverHandlerBundle bundle = handlersResult.getBundle();
		List<DataRequesterResult> dataRequesterResults = options.getDataRequesterList().stream()
				.map(dataRequester -> dataRequester.create(new RequestObject(bundle.getEventHandler().getPacketListReceiverAccepter(), clock)))
				.toList();

		List<PacketListReceiver> packetListReceiverList = new ArrayList<>();
		List<EnvironmentUpdater> environmentUpdaters = new ArrayList<>();

		dataRequesterResults.stream().map(DataRequesterResult::getStatusPacketListReceiver).forEachOrdered(packetListReceiverList::add);
		dataRequesterResults.stream().map(DataRequesterResult::getEnvironmentUpdater).forEachOrdered(environmentUpdaters::add);

		packetListReceiverList.add(new RoverEventUpdaterListReceiver(bundle.getEventHandler().getPacketListReceiverAccepter())); // will add events for each rover packet if there are any to add
		packetListReceiverList.add(new TracerEventUpdaterListReceiver(bundle.getEventHandler().getPacketListReceiverAccepter())); // will add events for each tracer packet if there are any to add
		if (options.hasCommands()) {
			packetListReceiverList.add(new AvailableCommandsListUpdater(options.getCommandInfoList(), false));
		}
		environmentUpdaterReference[0] = new EnvironmentUpdaterMultiplexer(environmentUpdaters);

		packetListReceiverList.add(new DataIdentifiablePacketListChecker());
		packetListReceiverList.add(new DaySummaryLogListReceiver());
		dataRequesterResults.stream().map(DataRequesterResult::getStatusEndPacketListReceiver).forEachOrdered(packetListReceiverList::add);
		packetListReceiverList.addAll(bundle.createDefaultPacketListReceivers());

		if (isValidate) {
			return 0;
		}
		analyticsManager.sendStartUp(ProgramType.REQUEST);
		return doRequest(new PacketListReceiverMultiplexer(packetListReceiverList), period, minimumWait);
	}
	private static int doRequest(PacketListReceiver packetListReceiver, Duration period, Duration minimumWait) {
		while (!Thread.currentThread().isInterrupted()) {
			long startTimeNanos = System.nanoTime();
			List<Packet> packets = new ArrayList<>();
			packetListReceiver.receive(packets);
			long timeTakenNanos = System.nanoTime() - startTimeNanos;

			long sleepTimeNanos = Math.max(minimumWait.toNanos(), period.toNanos() - timeTakenNanos);
			LOGGER.debug("Going to sleep for " + TimeUtil.nanosToSecondsString(sleepTimeNanos) + " seconds");
			try {
				Thread.sleep(Duration.ofNanos(sleepTimeNanos));
			} catch (InterruptedException ex) {
				Thread.currentThread().interrupt();
				break;
			}
		}
		LOGGER.info("Ending program. Must have been interrupted.");
		return SolarThingConstants.EXIT_CODE_INTERRUPTED;
	}


}
