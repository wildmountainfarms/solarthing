package me.retrodaredevil.solarthing.packets.collection;

import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZonedDateTime;
import java.time.temporal.ChronoUnit;
import java.time.zone.ZoneOffsetTransition;
import java.util.Base64;

/**
 * A {@link PacketCollectionIdGenerator} that generates a certain number of unique IDs per hour.
 */
@NullMarked
public final class HourIntervalPacketCollectionIdGenerator implements PacketCollectionIdGenerator {
	private static final Base64.Encoder UNIQUE_ENCODER = Base64.getEncoder().withoutPadding();

	private final int uniqueIdsInOneHour;
	private final @Nullable Integer uniqueCode;
	private final @Nullable String uniqueCodeEncoded;
	private final boolean shortVersion;

	public HourIntervalPacketCollectionIdGenerator(int uniqueIdsInOneHour, @Nullable Integer uniqueCode) {
		this(uniqueIdsInOneHour, uniqueCode, false);
	}
	/**
	 * @param uniqueIdsInOneHour The number of unique ids in an hour.
	 */
	public HourIntervalPacketCollectionIdGenerator(int uniqueIdsInOneHour, @Nullable Integer uniqueCode, boolean shortVersion) {
		this.uniqueIdsInOneHour = uniqueIdsInOneHour;
		this.uniqueCode = uniqueCode;
		uniqueCodeEncoded = uniqueCode == null ? null : encodeUniqueCode(uniqueCode);
		this.shortVersion = shortVersion;
		if(uniqueIdsInOneHour <= 0){
			throw new IllegalArgumentException("uniqueIdsInOneHour cannot be <= 0. It is: " + uniqueIdsInOneHour);
		}
	}
	static String encodeUniqueCode(int uniqueCode) {
		return UNIQUE_ENCODER.encodeToString(ByteBuffer.allocate(4).order(ByteOrder.BIG_ENDIAN).putInt(uniqueCode).array());
	}

	@Override
	public String generateId(ZonedDateTime zonedDateTime) {
		final int year = zonedDateTime.getYear();
		final int month = zonedDateTime.getMonth().getValue();
		final int day = zonedDateTime.getDayOfMonth();
		final int hour = zonedDateTime.getHour();
		final int progressNumber = getProgressNumber(zonedDateTime.toLocalTime());
		final String overlapSuffix = isRepeatedSlot(zonedDateTime, progressNumber) ? "~" : "";

		String uniqueIdsString = "" + uniqueIdsInOneHour;
		if (shortVersion) {
			int shortYear = year % 1000;
			String r = String.format("%02d%02d%02d,%02d,%0" + uniqueIdsString.length() + "d/" + uniqueIdsString, shortYear, month, day, hour, progressNumber);
			if (uniqueCode != null) {
				r += "|" + uniqueCodeEncoded;
			}
			return r + overlapSuffix;
		} else {
			String r = String.format("%d,%02d,%02d,%02d,(%0" + uniqueIdsString.length() + "d/" + uniqueIdsString + ")", year, month, day, hour, progressNumber);
			if (uniqueCode != null) {
				r += ",[%08x]".formatted(uniqueCode);
			}
			return r + overlapSuffix;
		}
	}

	private int getProgressNumber(LocalTime time) {
		int millisecondsInHour = time.getNano() / 1_000_000 + 1000 * (time.getSecond() + 60 * time.getMinute());
		double percent = millisecondsInHour / (1000.0 * 60.0 * 60.0);
		return (int) (percent * uniqueIdsInOneHour) + 1;
	}

	private boolean isRepeatedSlot(ZonedDateTime time, int progressNumber) {
		// Include the transition itself, since previousTransition uses a strict upper bound.
		ZoneOffsetTransition transition = time.getZone().getRules().previousTransition(time.toInstant().plusNanos(1));
		if (transition == null || !transition.isOverlap()) {
			return false;
		}
		// Mark the entire slot if any part of it occurred before the clocks went back.
		LocalDateTime hourStart = time.toLocalDateTime().truncatedTo(ChronoUnit.HOURS);
		LocalDateTime lastRepeatedTime = transition.getDateTimeBefore().minusNanos(1);
		int hourComparison = hourStart.compareTo(lastRepeatedTime.truncatedTo(ChronoUnit.HOURS));
		return hourComparison < 0 || (hourComparison == 0 && progressNumber <= getProgressNumber(lastRepeatedTime.toLocalTime()));
	}
}
