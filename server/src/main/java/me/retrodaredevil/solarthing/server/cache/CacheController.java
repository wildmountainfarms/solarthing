package me.retrodaredevil.solarthing.server.cache;

import me.retrodaredevil.solarthing.annotations.IsCouchDbSpecific;
import me.retrodaredevil.solarthing.type.cache.packets.IdentificationCacheDataPacket;
import me.retrodaredevil.solarthing.type.cache.packets.data.BatteryRecordDataCache;
import me.retrodaredevil.solarthing.type.cache.packets.data.ChargeControllerAccumulationDataCache;
import me.retrodaredevil.solarthing.type.cache.packets.data.FXAccumulationDataCache;
import org.checkerframework.checker.nullness.qual.EnsuresNonNull;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import tools.jackson.core.type.TypeReference;

import java.util.List;

import static java.util.Objects.requireNonNull;

@RestController
@RequestMapping({ "/cache", "/api/v1/cache" })
@IsCouchDbSpecific
@NullMarked
public class CacheController {

	// TODO cache handler is null when no CouchDB database is configured. We will need to rework that to support PostgreSQL.
	private final @Nullable CacheHandler cacheHandler;

	public CacheController(@Nullable CacheHandler cacheHandler) {
		this.cacheHandler = cacheHandler;
	}


	@GetMapping(
			path = "/" + ChargeControllerAccumulationDataCache.CACHE_NAME,
			produces = "application/json"
	)
	public List<IdentificationCacheDataPacket<ChargeControllerAccumulationDataCache>> getChargeControllerAccumulation(@RequestParam String sourceId, @RequestParam long startMillis, @RequestParam long endMillis) {
		requireNonNull(sourceId, "sourceId");
		requireCacheHandler();
		final TypeReference<IdentificationCacheDataPacket<ChargeControllerAccumulationDataCache>> typeReference = new TypeReference<>() {};
		return cacheHandler.getCachesFromDateMillis(typeReference, ChargeControllerAccumulationDataCache.CACHE_NAME, sourceId, startMillis, endMillis);
	}
	@GetMapping(
			path = "/" + FXAccumulationDataCache.CACHE_NAME,
			produces = "application/json"
	)
	public List<IdentificationCacheDataPacket<FXAccumulationDataCache>> getFXAccumulation(@RequestParam String sourceId, @RequestParam long startMillis, @RequestParam long endMillis) {
		requireNonNull(sourceId, "sourceId");
		requireCacheHandler();
		final TypeReference<IdentificationCacheDataPacket<FXAccumulationDataCache>> typeReference = new TypeReference<>() {};
		return cacheHandler.getCachesFromDateMillis(typeReference, FXAccumulationDataCache.CACHE_NAME, sourceId, startMillis, endMillis);
	}
	@GetMapping(
			path = "/" + BatteryRecordDataCache.CACHE_NAME,
			produces = "application/json"
	)
	public List<IdentificationCacheDataPacket<BatteryRecordDataCache>> getBatteryRecord(@RequestParam String sourceId, @RequestParam long startMillis, @RequestParam long endMillis) {
		requireNonNull(sourceId, "sourceId");
		requireCacheHandler();
		final TypeReference<IdentificationCacheDataPacket<BatteryRecordDataCache>> typeReference = new TypeReference<>() {};
		return cacheHandler.getCachesFromDateMillis(typeReference, BatteryRecordDataCache.CACHE_NAME, sourceId, startMillis, endMillis);
	}

	@EnsuresNonNull("cacheHandler")
	private void requireCacheHandler() {
		if (cacheHandler == null) {
			throw new UnsupportedOperationException("Cache endpoints are not supported when CouchDB is not configured!");
		}
	}
}
