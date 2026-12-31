package com.starcallingassist.services;

import java.util.concurrent.TimeUnit;
import java.util.function.LongSupplier;

public class CrowdsourceCooldown
{
	private static final long BASE_COOLDOWN_MILLIS = TimeUnit.MINUTES.toMillis(5);
	private static final long MAX_COOLDOWN_MILLIS = TimeUnit.MINUTES.toMillis(15);

	private final LongSupplier clock;

	private long cooldownUntil = 0L;
	private int consecutiveRejections = 0;
	private String lastServerMessage = null;

	public CrowdsourceCooldown()
	{
		this(System::currentTimeMillis);
	}

	public CrowdsourceCooldown(LongSupplier clock)
	{
		this.clock = clock;
	}

	public boolean isCoolingDown()
	{
		return remainingMillis() > 0;
	}

	public long remainingMillis()
	{
		long remaining = cooldownUntil - clock.getAsLong();
		return Math.max(0L, remaining);
	}

	public void noteRejected(String message)
	{
		long duration = Math.min(MAX_COOLDOWN_MILLIS, BASE_COOLDOWN_MILLIS << Math.min(consecutiveRejections, 10));
		consecutiveRejections++;
		cooldownUntil = clock.getAsLong() + duration;
		lastServerMessage = normalize(message);
	}

	public void noteAccepted()
	{
		clear();
	}

	public void clear()
	{
		consecutiveRejections = 0;
		cooldownUntil = 0L;
		lastServerMessage = null;
	}

	public String statusMessage()
	{
		String message = isCoolingDown()
			? "Crowdsourcing paused, retry in " + formatDuration(remainingMillis())
			: "Crowdsourcing active";

		if (lastServerMessage != null)
		{
			message += ". Server said: " + lastServerMessage;
		}

		return message;
	}

	private static String normalize(String message)
	{
		if (message == null)
		{
			return null;
		}

		String trimmed = message.trim();
		return trimmed.isEmpty() ? null : trimmed;
	}

	private static String formatDuration(long millis)
	{
		long seconds = (millis + 999L) / 1000L;
		if (seconds >= 60L)
		{
			long minutes = seconds / 60L;
			long remainingSeconds = seconds % 60L;
			return remainingSeconds == 0L
				? minutes + "m"
				: minutes + "m " + remainingSeconds + "s";
		}

		return seconds + "s";
	}
}
