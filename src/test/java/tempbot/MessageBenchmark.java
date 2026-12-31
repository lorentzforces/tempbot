package tempbot;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Proxy;
import java.util.Arrays;
import java.util.List;
import net.dv8tion.jda.api.JDA;
import net.dv8tion.jda.api.entities.Message;
import net.dv8tion.jda.api.entities.User;
import net.dv8tion.jda.api.entities.channel.unions.MessageChannelUnion;
import net.dv8tion.jda.api.events.message.MessageReceivedEvent;
import net.dv8tion.jda.api.requests.restaction.MessageCreateAction;
import org.tinylog.configuration.Configuration;
import tempbot.engine.UserInputProcessor;

/** A single-threaded, offline workload for BotEventHandler.onMessageReceived. */
public final class MessageBenchmark {
	private static final int BATCHES = 20_000;
	private int replies;
	private int characters;

	public static void main(String[] args) {
		Configuration.replace(LogConfigurer.configureLogging(
			Constants.LogLevel.ERROR, Constants.LogOutput.CONSOLE, Constants.LogFormat.NON_DEV
		));
		new MessageBenchmark().run();
	}

	private void run() {
		final var handler = new BotEventHandler(
			new UserInputProcessor(ProcessorData.createAllDimensions()), Constants.CommandScope.GUILD
		);
		final var events = List.of(
			event("See you at 4 tomorrow!", false),
			event("It is 32 F outside", false),
			event("32 F and 23 F and 32 F", false),
			event("-300 C", false),
			event("40mph", false),
			event("32 F", true)
		);

		for (int i = 0; i < 3; i++) {
			measure(handler, events);
		}
		final long[] times = new long[5];
		for (int i = 0; i < times.length; i++) {
			times[i] = measure(handler, events);
			System.out.printf("%d events in %.1f ms (%d replies, %d characters)%n",
				BATCHES * events.size(), times[i] / 1e6, replies, characters);
		}
		Arrays.sort(times);
		System.out.printf("Median: %,.0f events/s%n",
			BATCHES * events.size() * 1e9 / times[times.length / 2]);
	}

	private long measure(BotEventHandler handler, List<MessageReceivedEvent> events) {
		replies = characters = 0;
		final long start = System.nanoTime();
		for (int i = 0; i < BATCHES; i++) {
			for (final var event : events) {
				handler.onMessageReceived(event);
			}
		}
		final long elapsed = System.nanoTime() - start;
		// Single, multiple and out-of-range temperatures each generate one reply.
		if (replies != BATCHES * 3 || characters == 0) {
			throw new IllegalStateException("Unexpected callback output: " + replies + " replies");
		}
		return elapsed;
	}

	// Reuse real JDA events. Only the Discord objects at the edges are stand-ins.
	private MessageReceivedEvent event(String text, boolean bot) {
		final var api = stub(JDA.class, (proxy, method, args) -> {
			throw new UnsupportedOperationException(method.getName());
		});
		final var user = stub(User.class, (proxy, method, args) -> switch (method.getName()) {
			case "isBot" -> bot;
			default -> throw new UnsupportedOperationException(method.getName());
		});
		final var action = stub(MessageCreateAction.class, (proxy, method, args) -> {
			if (!method.getName().equals("queue")) {
				throw new UnsupportedOperationException(method.getName());
			}
			replies++;
			return null;
		});
		final var channel = stub(MessageChannelUnion.class, (proxy, method, args) -> {
			if (!method.getName().equals("sendMessage")) {
				throw new UnsupportedOperationException(method.getName());
			}
			characters += ((CharSequence) args[0]).length();
			return action;
		});
		final var message = stub(Message.class, (proxy, method, args) -> switch (method.getName()) {
			case "getAuthor" -> user;
			case "getContentStripped" -> text;
			case "getIdLong" -> 1L;
			case "getChannel" -> channel;
			default -> throw new UnsupportedOperationException(method.getName());
		});
		return new MessageReceivedEvent(api, 1L, message);
	}

	private static <T> T stub(Class<T> type, InvocationHandler handler) {
		return type.cast(Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[]{type}, handler));
	}
}
