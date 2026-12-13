package me.retrodaredevil.solarthing.program.subprogram.run;

import me.retrodaredevil.couchdb.CouchDbUtil;
import me.retrodaredevil.couchdbjava.CouchDbInstance;
import me.retrodaredevil.solarthing.PacketGroupReceiver;
import me.retrodaredevil.solarthing.SolarThingConstants;
import me.retrodaredevil.solarthing.annotations.UtilityClass;
import me.retrodaredevil.solarthing.commands.packets.open.CommandOpenPacket;
import me.retrodaredevil.solarthing.config.databases.DatabaseConfig;
import me.retrodaredevil.solarthing.config.databases.implementations.CouchDbDatabaseSettings;
import me.retrodaredevil.solarthing.config.options.PacketHandlingOption;
import me.retrodaredevil.solarthing.database.DatabaseDocumentKeyMap;
import me.retrodaredevil.solarthing.database.MillisQueryBuilder;
import me.retrodaredevil.solarthing.database.SolarThingDatabase;
import me.retrodaredevil.solarthing.database.couchdb.CouchDbSolarThingDatabase;
import me.retrodaredevil.solarthing.database.exception.SolarThingDatabaseException;
import me.retrodaredevil.solarthing.packets.collection.PacketCollection;
import me.retrodaredevil.solarthing.packets.collection.StoredPacketGroup;
import me.retrodaredevil.solarthing.packets.handling.*;
import org.jspecify.annotations.NullMarked;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.InstantSource;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

@UtilityClass
@NullMarked
public class CommandUtil {
	private CommandUtil() { throw new UnsupportedOperationException(); }
	private static final Logger LOGGER = LoggerFactory.getLogger(CommandUtil.class);

	/**
	 * Gets packet handlers that will download requested commands
	 * @param databaseConfigs The list of database configs
	 * @param packetGroupReceiver Receives data that has been downloaded. Note that this may be called in a separate thread, so make sure it is thread safe
	 * @param options The options object
	 * @return A list of packet handlers that, when called, will possibly download commands and then forward those commands to {@code packetGroupReceiver}
	 */
	public static List<PacketHandler> getCommandRequesterHandlerList(InstantSource instantSource, List<DatabaseConfig> databaseConfigs, PacketGroupReceiver packetGroupReceiver, PacketHandlingOption options) {
		final List<PacketHandler> commandRequesterHandlerList = new ArrayList<>(); // Handlers to request and get new commands to send (This may block the current thread). (This doesn't actually handle packets)
		for(DatabaseConfig config : databaseConfigs){
			if(CouchDbDatabaseSettings.TYPE.equals(config.getType())){
				CouchDbDatabaseSettings settings = (CouchDbDatabaseSettings) config.requireDatabaseSettings();
				CouchDbInstance instance = CouchDbUtil.createInstance(settings.getCouchProperties(), settings.getOkHttpProperties());
				SolarThingDatabase database = CouchDbSolarThingDatabase.create(instance);

				FrequencySettings frequencySettings = config.requireDatabaseUsageSettings().getCommandDownloadFrequencySettings();
				// If frequencySettings is null, then we must have explicitly disallowed command download from this database config
				if (frequencySettings != null) {
					LOGGER.info(SolarThingConstants.SUMMARY_MARKER, "Commands will be downloaded from database: " + settings);
					PacketHandler packetHandler = new PacketHandler() {
						private final SecurityPacketReceiver securityPacketReceiver = new SecurityPacketReceiver(
								instantSource,
								DatabaseDocumentKeyMap.createFromDatabase(database),
								packetGroupReceiver,
								new SecurityPacketReceiver.InstanceTargetPredicate(options.getSourceId(), options.getFragmentId()),
								Collections.singleton(CommandOpenPacket.class),
								System.currentTimeMillis(),
								options.getFragmentId(),
								options.getSourceId(),
								database.getEventDatabase()
						);

						@Override
						public void handle(PacketCollection packetCollection) throws PacketHandleException {
							final List<StoredPacketGroup> packetGroups;
							try {
								packetGroups = database.getOpenDatabase().query(new MillisQueryBuilder().startKey(System.currentTimeMillis() - 5 * 60 * 1000).build());
							} catch (SolarThingDatabaseException e) {
								throw new PacketHandleException("Failed to query open database", e);
							}
							securityPacketReceiver.receivePacketGroups(packetGroups);
						}
					};
					commandRequesterHandlerList.add(new ThrottleFactorPacketHandler(new AsyncPacketHandlerWrapper(new PrintPacketHandleExceptionWrapper(
							packetHandler
					)), frequencySettings));
				}
			}
		}
		return commandRequesterHandlerList;
	}
}
