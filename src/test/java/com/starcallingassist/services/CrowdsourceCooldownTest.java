package com.starcallingassist.services;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;
import org.junit.Test;

public class CrowdsourceCooldownTest
{
	private static final String REJECTED_MESSAGE = "Invalid key. Go to discord.gg/starminers to generate a valid key.";

	private final AtomicLong now = new AtomicLong(1_000_000L);

	private final CrowdsourceCooldown cooldown = new CrowdsourceCooldown(now::get);

	@Test
	public void startsActive()
	{
		assertFalse(cooldown.isCoolingDown());
		assertEquals(0L, cooldown.remainingMillis());
	}

	@Test
	public void blocksForFiveMinutesAfterFirstRejection()
	{
		cooldown.noteRejected(REJECTED_MESSAGE);

		assertTrue(cooldown.isCoolingDown());
		assertEquals(TimeUnit.MINUTES.toMillis(5), cooldown.remainingMillis());
	}

	@Test
	public void doublesCooldownUpToFifteenMinutes()
	{
		cooldown.noteRejected(REJECTED_MESSAGE);
		assertEquals(TimeUnit.MINUTES.toMillis(5), cooldown.remainingMillis());

		now.addAndGet(TimeUnit.MINUTES.toMillis(5));
		cooldown.noteRejected(REJECTED_MESSAGE);
		assertEquals(TimeUnit.MINUTES.toMillis(10), cooldown.remainingMillis());

		now.addAndGet(TimeUnit.MINUTES.toMillis(10));
		cooldown.noteRejected(REJECTED_MESSAGE);
		assertEquals(TimeUnit.MINUTES.toMillis(15), cooldown.remainingMillis());

		now.addAndGet(TimeUnit.MINUTES.toMillis(15));
		cooldown.noteRejected(REJECTED_MESSAGE);
		assertEquals(TimeUnit.MINUTES.toMillis(15), cooldown.remainingMillis());
	}

	@Test
	public void expiresWhenClockPassesCooldown()
	{
		cooldown.noteRejected(REJECTED_MESSAGE);

		now.addAndGet(TimeUnit.MINUTES.toMillis(5));

		assertFalse(cooldown.isCoolingDown());
		assertEquals(0L, cooldown.remainingMillis());
	}

	@Test
	public void acceptedResetsCooldownAndBackoff()
	{
		cooldown.noteRejected(REJECTED_MESSAGE);
		now.addAndGet(TimeUnit.MINUTES.toMillis(5));
		cooldown.noteRejected(REJECTED_MESSAGE);

		cooldown.noteAccepted();
		assertFalse(cooldown.isCoolingDown());

		cooldown.noteRejected(REJECTED_MESSAGE);
		assertEquals(TimeUnit.MINUTES.toMillis(5), cooldown.remainingMillis());
	}

	@Test
	public void clearResetsCooldownAndBackoff()
	{
		cooldown.noteRejected(REJECTED_MESSAGE);
		cooldown.noteRejected(REJECTED_MESSAGE);

		cooldown.clear();
		assertFalse(cooldown.isCoolingDown());
		assertEquals(0L, cooldown.remainingMillis());

		cooldown.noteRejected(REJECTED_MESSAGE);
		assertEquals(TimeUnit.MINUTES.toMillis(5), cooldown.remainingMillis());
	}

	@Test
	public void statusMessageIncludesServerBodyAndRemainingTime()
	{
		cooldown.noteRejected(REJECTED_MESSAGE);
		now.addAndGet(TimeUnit.SECONDS.toMillis(60));

		String status = cooldown.statusMessage();

		assertTrue(status.contains(REJECTED_MESSAGE));
		assertTrue(status.contains("4m"));
		assertTrue(status.contains("retry in"));
	}
}
