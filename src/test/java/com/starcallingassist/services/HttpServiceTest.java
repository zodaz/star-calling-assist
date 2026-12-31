package com.starcallingassist.services;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.io.IOException;
import okhttp3.MediaType;
import okhttp3.Protocol;
import okhttp3.Request;
import okhttp3.Response;
import okhttp3.ResponseBody;
import org.junit.Test;

public class HttpServiceTest
{
	private static final String REJECTED_MESSAGE = "Invalid key. Go to discord.gg/starminers to generate a valid key.";

	private final HttpService httpService = new HttpService();

	@Test
	public void unauthorizedResponseStartsCooldownAndReturnsServerMessage() throws IOException
	{
		Response res = response(401, "Unauthorized", "  " + REJECTED_MESSAGE + "\n");

		String message = httpService.failureMessage(res);
		res.close();

		assertTrue(httpService.isCoolingDown());
		assertTrue(message.contains(REJECTED_MESSAGE));
		assertTrue(message.contains("retry in"));
	}

	@Test
	public void nonUnauthorizedResponseReturnsServerMessageWithoutCooldown() throws IOException
	{
		Response res = response(500, "Internal Server Error", "Server exploded");

		String message = httpService.failureMessage(res);
		res.close();

		assertFalse(httpService.isCoolingDown());
		assertEquals("Server exploded", message);
	}

	@Test
	public void unauthorizedResponseFallsBackToStatusMessageWhenBodyEmpty() throws IOException
	{
		Response res = response(401, "Unauthorized", "");

		String message = httpService.failureMessage(res);
		res.close();

		assertTrue(httpService.isCoolingDown());
		assertTrue(message.contains("Unauthorized"));
		assertTrue(message.contains("retry in"));
	}

	private static Response response(int code, String message, String body)
	{
		Response.Builder builder = new Response.Builder()
			.request(new Request.Builder().url("http://localhost").build())
			.protocol(Protocol.HTTP_1_1)
			.code(code)
			.message(message);

		if (body != null)
		{
			builder.body(ResponseBody.create(MediaType.parse("text/plain"), body));
		}

		return builder.build();
	}
}
