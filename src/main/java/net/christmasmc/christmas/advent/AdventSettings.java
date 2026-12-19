package net.christmasmc.christmas.advent;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.DateTimeException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.Month;
import java.time.ZoneId;
import java.time.format.TextStyle;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Properties;
import java.util.stream.IntStream;

import net.christmasmc.christmas.ChristmasMod;

/**
 * The server's Advent schedule, read from {@code config/xmasjolly26.properties} each time a server starts.
 *
 * <p>In {@code daily} mode, day 1 opens on {@code start_date} at {@code start_hour} and each later day opens at
 * midnight, in {@code timezone}. In {@code all_open} mode every day is open at once and dates are ignored.
 *
 * <p>{@code doors} says which day each calendar door's features open on: entry 0 is door 1. A door set to day 0
 * is open from the start, before day 1.
 */
public record AdventSettings(boolean allOpen, LocalDateTime start, ZoneId zone, List<Integer> doors) {
	public static final String FILE = "xmasjolly26.properties";

	public AdventSettings {
		doors = List.copyOf(doors);
		if (doors.size() != AdventSchedule.LAST_DAY) throw new IllegalArgumentException("Expected " + AdventSchedule.LAST_DAY + " doors");
		for (int day : doors) checkDay(day);
	}

	/** A schedule with every door on its own day. */
	public AdventSettings(boolean allOpen, LocalDateTime start, ZoneId zone) {
		this(allOpen, start, zone, defaultDoors());
	}

	public static List<Integer> defaultDoors() {
		return IntStream.rangeClosed(1, AdventSchedule.LAST_DAY).boxed().toList();
	}

	private static int checkDay(int day) {
		if (day < 0 || day > AdventSchedule.LAST_DAY)
			throw new IllegalArgumentException("A door opens on day 0 to " + AdventSchedule.LAST_DAY + ", not " + day);
		return day;
	}

	/** The day a door's features open on. Content with no door (0 or less) is always open. */
	public int doorDay(int door) {
		if (door <= 0) return 0;
		return doors.get(Math.min(door, AdventSchedule.LAST_DAY) - 1);
	}

	/** This schedule with one door moved to another day. */
	public AdventSettings withDoor(int door, int day) {
		if (door < 1 || door > AdventSchedule.LAST_DAY) throw new IllegalArgumentException("No door " + door);
		var moved = new ArrayList<>(doors);
		moved.set(door - 1, checkDay(day));
		return new AdventSettings(allOpen, start, zone, moved);
	}

	public AdventSettings withDefaultDoors() {
		return new AdventSettings(allOpen, start, zone, defaultDoors());
	}

	/** The release schedule: December 19 at 10:00 New York time, with the older JVM properties still honored. */
	public static AdventSettings defaults() {
		return forYear(Integer.getInteger("christmas.year", 2026));
	}

	public static AdventSettings forYear(int year) {
		return new AdventSettings(false,
				LocalDateTime.of(year, Month.DECEMBER, AdventSchedule.START_DAY, AdventSchedule.START_HOUR, 0),
				ZoneId.of(System.getProperty("christmas.timezone", "America/New_York")));
	}

	/** The Advent day at a local time in this schedule's zone, from 0 (not open yet) to the last day. */
	public int dayAt(LocalDateTime now) {
		if (allOpen) return AdventSchedule.LAST_DAY;
		if (now.isBefore(start)) return 0;
		long day = ChronoUnit.DAYS.between(start.toLocalDate(), now.toLocalDate()) + 1;
		return (int) Math.min(AdventSchedule.LAST_DAY, day);
	}

	public int today() {
		return dayAt(LocalDateTime.now(zone));
	}

	/** The calendar date a day opens on. */
	public LocalDate date(int day) {
		return start.toLocalDate().plusDays(Math.max(day, 1) - 1L);
	}

	/** "December 21" in daily mode, or "Advent day 3" when dates don't apply. */
	public String dateLabel(int day) {
		if (allOpen) return "Advent day " + day;
		var date = date(day);
		return date.getMonth().getDisplayName(TextStyle.FULL, Locale.ENGLISH) + " " + date.getDayOfMonth();
	}

	public String describe() {
		String schedule = allOpen ? "all " + AdventSchedule.LAST_DAY + " Advent days open"
				: "Advent day 1 opens " + date(1) + " at " + start.toLocalTime() + " (" + zone.getId() + ")";
		return doors.equals(defaultDoors()) ? schedule : schedule + ", doors open on days " + doors;
	}

	/** Reads the settings, filling any missing key from {@code fallback}. Throws on a bad value. */
	public static AdventSettings parse(Properties properties, AdventSettings fallback) {
		String mode = properties.getProperty("mode", fallback.allOpen ? "all_open" : "daily").trim().toLowerCase(Locale.ROOT);
		boolean allOpen = switch (mode) {
			case "daily" -> false;
			case "all_open" -> true;
			default -> throw new IllegalArgumentException("mode must be daily or all_open, not " + mode);
		};
		LocalDate date = LocalDate.parse(properties.getProperty("start_date", fallback.start.toLocalDate().toString()).trim());
		int hour = Integer.parseInt(properties.getProperty("start_hour", Integer.toString(fallback.start.getHour())).trim());
		if (hour < 0 || hour > 23) throw new IllegalArgumentException("start_hour must be 0 to 23, not " + hour);
		ZoneId zone = ZoneId.of(properties.getProperty("timezone", fallback.zone.getId()).trim());
		var doors = new ArrayList<Integer>();
		for (int door = 1; door <= AdventSchedule.LAST_DAY; door++)
			doors.add(Integer.parseInt(properties.getProperty("door." + door, Integer.toString(fallback.doorDay(door))).trim()));
		return new AdventSettings(allOpen, date.atTime(LocalTime.of(hour, 0)), zone, doors);
	}

	/** Loads the file, writing one with the defaults if it is missing. A broken file falls back to the defaults. */
	public static AdventSettings load(Path file) {
		var fallback = defaults();
		if (!Files.exists(file)) {
			write(file, fallback);
			return fallback;
		}
		try (var reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
			var properties = new Properties();
			properties.load(reader);
			return parse(properties, fallback);
		} catch (IOException | IllegalArgumentException | DateTimeException error) {
			ChristmasMod.LOGGER.error("Could not read {}, so the default Advent schedule applies: {}", file, error.getMessage());
			return fallback;
		}
	}

	public static void write(Path file, AdventSettings settings) {
		var doorLines = new StringBuilder();
		for (int door = 1; door <= AdventSchedule.LAST_DAY; door++)
			doorLines.append("# Door ").append(door).append(": ").append(AdventSchedule.title(door))
					.append("\ndoor.").append(door).append('=').append(settings.doorDay(door)).append('\n');
		String text = """
				# Christmas mod: Advent calendar schedule. Edits apply the next time the server or world starts.
				# /christmas door changes apply at once and are saved back to this file.
				#
				# mode=daily     opens one Advent day at a time, starting on start_date.
				# mode=all_open  opens all %d days at once and ignores the dates below.
				mode=%s
				#
				# Day 1 opens on start_date (YYYY-MM-DD) at start_hour (0-23). Each later day opens at midnight.
				# To push the event back, move start_date. Everything stays open after the last day.
				start_date=%s
				start_hour=%d
				# A time zone ID such as America/New_York, Europe/London or UTC.
				timezone=%s
				#
				# Which day each calendar door's features open on (0-%d). Every door starts on its own day.
				# Move a door to open its recipes, mobs, landmarks, presents and advancements on another day.
				# Day 0 opens a door from the start. Operators can also use /christmas door <door> <day>.
				%s#
				# Operators can still use /christmas day 0-%d to hold a day, and /christmas day auto to return to this schedule.
				""".formatted(AdventSchedule.LAST_DAY, settings.allOpen ? "all_open" : "daily", settings.start.toLocalDate(),
				settings.start.getHour(), settings.zone.getId(), AdventSchedule.LAST_DAY, doorLines, AdventSchedule.LAST_DAY);
		try {
			if (file.getParent() != null) Files.createDirectories(file.getParent());
			Files.writeString(file, text, StandardCharsets.UTF_8);
		} catch (IOException error) {
			ChristmasMod.LOGGER.warn("Could not write {}: {}", file, error.getMessage());
		}
	}
}
