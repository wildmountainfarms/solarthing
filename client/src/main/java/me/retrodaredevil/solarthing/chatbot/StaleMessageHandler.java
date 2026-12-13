package me.retrodaredevil.solarthing.chatbot;

import me.retrodaredevil.solarthing.message.MessageSender;
import org.jspecify.annotations.NullMarked;

import java.time.Duration;
import java.time.Instant;
import java.time.InstantSource;

@NullMarked
public class StaleMessageHandler implements ChatBotHandler {
	private static final Duration GRACE_PERIOD = Duration.ofSeconds(7);
	private final InstantSource instantSource;

	public StaleMessageHandler(InstantSource instantSource) {
		this.instantSource = instantSource;
	}

	@Override
	public boolean handleMessage(Message message, MessageSender messageSender) {
		Instant timestamp = message.getTimestamp();
		Instant now = instantSource.instant();
		if (now.minus(GRACE_PERIOD).isAfter(timestamp)) {
			messageSender.sendMessage("Sorry! Try sending '" + message.getText() + "' again. It took too long to process.");
			return true;
		}

		return false;
	}
}
