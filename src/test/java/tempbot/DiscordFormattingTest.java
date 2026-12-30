package tempbot;

import java.util.List;
import java.util.Set;
import org.junit.Test;
import tempbot.engine.UserInputProcessor;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.is;

public class DiscordFormattingTest {

	private final UserInputProcessor processor = new UserInputProcessor(Set.of(
		ProcessorData.createDistanceDimension(),
		ProcessorData.createTemperatureDimension()
	));

	@Test
	public void
	leadingZerosDoNotUseUpPrecision() {
		assertThat(format("1 m", "mi"), is("**1 m** = **%.6f mi**\n".formatted(0.000621)));
		assertThat(format("0.1 m", "mi"), is("**%.1f m** = **%.7f mi**\n".formatted(0.1, 0.0000621)));
	}

	@Test
	public void
	normalPrecisionResumesAfterASmallNegativeValue() {
		assertThat(format("-0.012345 C", "K"),
			is("**%.4f °C** = **%.3f K**\n".formatted(-0.0123, 273.138)));
		assertThat(format("1.23456 mi", "m"),
			is("**%.3f mi** = **%,.3f m**\n".formatted(1.235, 1986.827)));
		assertThat(format("0 m", "mi"), is("**0 m** = **0 mi**\n"));
	}

	private String
	format(String source, String destination) {
		final var result = processor.processSpecificConversionRequest(source, destination);
		final var output = new StringBuilder();
		DiscordFormatting.formatProcessingResults(List.of(result), output);
		return output.toString();
	}
}
