package me.retrodaredevil.solarthing.packets.collection;

import org.jspecify.annotations.NullMarked;
import org.junit.jupiter.api.Test;

import java.time.*;

import static org.junit.jupiter.api.Assertions.assertEquals;

@NullMarked
final class PacketCollectionTests {
	@Test
	void testHourInterval(){
		PacketCollectionIdGenerator idGenerator = new HourIntervalPacketCollectionIdGenerator(60, null);
		assertEquals("2019,01,01,12,(01/60)", idGenerator.generateId(
				LocalDateTime.of(
						LocalDate.of(2019, 1, 1),
						LocalTime.of(12, 0, 0)
				).atZone(ZoneId.systemDefault())
		));

		assertEquals("2019,01,01,12,(01/60)", idGenerator.generateId(
				LocalDateTime.of(
						LocalDate.of(2019, 1, 1),
						LocalTime.of(12, 0, 0, 999_999_999)
				).atZone(ZoneId.systemDefault())
		));

		assertEquals("2019,01,01,12,(02/60)", idGenerator.generateId(
				LocalDateTime.of(
						LocalDate.of(2019, 1, 1),
						LocalTime.of(12, 1, 0)
				).atZone(ZoneId.systemDefault())
		));

		assertEquals("2019,01,01,12,(31/60)", idGenerator.generateId(
				LocalDateTime.of(
						LocalDate.of(2019, 1, 1),
						LocalTime.of(12, 30, 0)
				).atZone(ZoneId.systemDefault())
		));

		assertEquals("2019,01,01,12,(60/60)", idGenerator.generateId(
				LocalDateTime.of(
						LocalDate.of(2019, 1, 1),
						LocalTime.of(12, 59, 1)
				).atZone(ZoneId.systemDefault())
		));

		assertEquals("2019,01,01,13,(46/60)", idGenerator.generateId(
				LocalDateTime.of(
						LocalDate.of(2019, 1, 1),
						LocalTime.of(13, 45, 0, 250_000_000)
				).atZone(ZoneId.systemDefault())
		));
	}
	@Test
	void testHourIntervalWithUniqueCode() {
		PacketCollectionIdGenerator idGenerator = new HourIntervalPacketCollectionIdGenerator(60, 255);
		ZonedDateTime zonedDateTime = LocalDateTime.of(
				LocalDate.of(2019, 1, 1),
				LocalTime.of(12, 0, 0)
		).atZone(ZoneId.systemDefault());
		assertEquals("2019,01,01,12,(01/60),[000000ff]", idGenerator.generateId(zonedDateTime));
	}
	@Test
	void testHourIntervalFewUnique() {
		PacketCollectionIdGenerator idGenerator = new HourIntervalPacketCollectionIdGenerator(9, null);
		ZonedDateTime zonedDateTime = LocalDateTime.of(
				LocalDate.of(2019, 1, 1),
				LocalTime.of(9, 0, 0)
		).atZone(ZoneId.systemDefault());
		assertEquals("2019,01,01,09,(1/9)", idGenerator.generateId(zonedDateTime));
	}
	@Test
	void testHourIntervalShort(){
		PacketCollectionIdGenerator idGenerator = new HourIntervalPacketCollectionIdGenerator(60, null, true);
		assertEquals("190101,12,01/60", idGenerator.generateId(
				LocalDateTime.of(
						LocalDate.of(2019, 1, 1),
						LocalTime.of(12, 0, 0)
				).atZone(ZoneId.systemDefault())
		));

		assertEquals("190101,12,01/60", idGenerator.generateId(
				LocalDateTime.of(
						LocalDate.of(2019, 1, 1),
						LocalTime.of(12, 0, 0, 999_999_999)
				).atZone(ZoneId.systemDefault())
		));

		assertEquals("190101,12,02/60", idGenerator.generateId(
				LocalDateTime.of(
						LocalDate.of(2019, 1, 1),
						LocalTime.of(12, 1, 0)
				).atZone(ZoneId.systemDefault())
		));
	}
	@Test
	void testHourIntervalWithShortUniqueCode() {
		PacketCollectionIdGenerator idGenerator = new HourIntervalPacketCollectionIdGenerator(60, 1173894740, true);
		ZonedDateTime zonedDateTime = LocalDateTime.of(
				LocalDate.of(2019, 1, 1),
				LocalTime.of(12, 0, 0)
		).atZone(ZoneId.systemDefault());
		assertEquals("190101,12,01/60|Rfg2VA", idGenerator.generateId(zonedDateTime));
	}

	@Test
	void testFallBackSeparatesRepeatedHourInBothFormats() {
		ZoneId zone = ZoneId.of("America/Chicago");
		ZonedDateTime first = Instant.parse("2026-11-01T06:00:00Z").atZone(zone);
		ZonedDateTime second = first.plusHours(1);

		PacketCollectionIdGenerator longIds = new HourIntervalPacketCollectionIdGenerator(60, 255);
		assertEquals("2026,11,01,01,(01/60),[000000ff]", longIds.generateId(first));
		assertEquals("2026,11,01,01,(01/60),[000000ff]~", longIds.generateId(second));
		assertEquals("2026,11,01,02,(01/60),[000000ff]", longIds.generateId(second.plusHours(1)));

		PacketCollectionIdGenerator shortIds = new HourIntervalPacketCollectionIdGenerator(60, 255, true);
		assertEquals("261101,01,01/60|AAAA/w", shortIds.generateId(first));
		assertEquals("261101,01,01/60|AAAA/w~", shortIds.generateId(second));
	}

	@Test
	void testFallBackMarksEntireSlotWhenOverlapEndsMidSlot() {
		ZoneId zone = ZoneId.of("America/Goose_Bay");
		ZonedDateTime firstMidnight = Instant.parse("2009-11-01T03:00:00Z").atZone(zone);
		ZonedDateTime secondMidnight = firstMidnight.plusHours(1);
		PacketCollectionIdGenerator idGenerator = new HourIntervalPacketCollectionIdGenerator(30, null, true);

		// Goose Bay rolled back from 00:01 to 23:01 the previous day, so the overlap ends
		//   halfway through the 00:00–00:02 slot. The second pass keeps '~' through 00:01
		//   to avoid reusing the first midnight's ID. The next slot starts at 00:02.
		assertEquals("091101,00,01/30", idGenerator.generateId(firstMidnight));
		assertEquals("091101,00,01/30~", idGenerator.generateId(secondMidnight));
		assertEquals("091101,00,01/30~", idGenerator.generateId(secondMidnight.plusMinutes(1)));
		assertEquals("091101,00,02/30", idGenerator.generateId(secondMidnight.plusMinutes(2)));
	}
}
