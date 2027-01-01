package com.starcallingassist.services;

import com.google.inject.Inject;
import com.google.inject.Singleton;
import com.starcallingassist.StarCallingAssistConfig;
import com.starcallingassist.StarCallingAssistPlugin;
import com.starcallingassist.modules.crowdsourcing.objects.CallStarPayload;
import java.io.IOException;
import static net.runelite.http.api.RuneLiteAPI.GSON;
import okhttp3.Callback;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;
import okhttp3.ResponseBody;

@Singleton
public class HttpService
{
	@Inject
	private StarCallingAssistConfig starConfig;

	@Inject
	private StarCallingAssistPlugin plugin;

	@Inject
	private OkHttpClient okHttpClient;

	private final CrowdsourceCooldown cooldown = new CrowdsourceCooldown();

	public boolean isCoolingDown()
	{
		return cooldown.isCoolingDown();
	}

	public String cooldownMessage()
	{
		return cooldown.statusMessage();
	}

	public void clearCooldown()
	{
		cooldown.clear();
	}

	public void noteAccepted()
	{
		cooldown.noteAccepted();
	}

	public String failureMessage(Response res)
	{
		String serverMessage = null;
		ResponseBody body = res.body();
		if (body != null)
		{
			try
			{
				String bodyText = body.string().trim();
				if (!bodyText.isEmpty())
				{
					serverMessage = bodyText;
				}
			}
			catch (IOException ignored)
			{
			}
		}

		if (serverMessage == null)
		{
			serverMessage = res.message();
		}

		if (res.code() == 401)
		{
			cooldown.noteRejected(serverMessage);
			return cooldown.statusMessage();
		}

		return serverMessage == null ? "" : serverMessage;
	}

	public void post(CallStarPayload payload, Callback callback) throws IllegalArgumentException
	{
		Request request = new Request.Builder()
			.url(starConfig.getEndpoint().replaceAll("\\s", ""))
			.addHeader("authorization", starConfig.getAuthorization().replaceAll("\\s", ""))
			.post(RequestBody.create(MediaType.parse("application/json"), GSON.toJson(payload)))
			.build();

		okHttpClient.newCall(request).enqueue(callback);
	}

	public void get(Callback callback)
	{
		Request request = new Request.Builder()
			.url(starConfig.getEndpoint())
			.addHeader("authorization", starConfig.getAuthorization())
			.addHeader("plugin", plugin.getName())
			.get()
			.build();

		okHttpClient.newCall(request).enqueue(callback);
	}
}
