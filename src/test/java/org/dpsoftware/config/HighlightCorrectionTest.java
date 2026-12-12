package org.dpsoftware.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.dataformat.yaml.YAMLFactory;
import org.junit.jupiter.api.Test;

import java.awt.*;

import static org.junit.jupiter.api.Assertions.*;

class HighlightCorrectionTest {

    private final ObjectMapper yaml = new ObjectMapper(new YAMLFactory());

    /**
     * Checks neutral defaults for older and partial YAML profiles and verifies that saved gains round-trip.
     *
     * @throws Exception if the mapper cannot read or write the profile
     */
    @Test
    void existingProfilesAndUnspecifiedChannelsUseNeutralGains() throws Exception {
        assertEquals(HighlightCorrection.NEUTRAL, yaml.readValue("{}", Configuration.class).getHighlightCorrection());
        assertEquals(HighlightCorrection.NEUTRAL, yaml.readValue("highlightCorrection: null", Configuration.class).getHighlightCorrection());
        Configuration config = yaml.readValue("highlightCorrection: {green: 92}", Configuration.class);

        assertEquals(new HighlightCorrection(100, 92, 100), config.getHighlightCorrection());
        assertEquals(config.getHighlightCorrection(), yaml.readValue(yaml.writeValueAsString(config), Configuration.class).getHighlightCorrection());
    }

    /**
     * Checks that repeated correction starts from the original frame and that neutral gains reuse it.
     */
    @Test
    void repeatedSendsCorrectAllLedsWithoutChangingTheOriginalFrame() {
        Color[] original = {Color.WHITE, new Color(50, 100, 200), Color.BLACK};
        Color[] expected = {new Color(255, 235, 255), new Color(50, 100, 200), Color.BLACK};
        HighlightCorrection correction = new HighlightCorrection(100, 92, 100);

        assertArrayEquals(expected, correction.apply(original, 2.2));
        assertArrayEquals(expected, correction.apply(original, 2.2));
        assertArrayEquals(new Color[]{Color.WHITE, new Color(50, 100, 200), Color.BLACK}, original);
        assertSame(original, HighlightCorrection.NEUTRAL.apply(original, 2.2));
    }
}
