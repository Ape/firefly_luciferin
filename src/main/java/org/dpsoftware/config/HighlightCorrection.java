/*
  HighlightCorrection.java

  Firefly Luciferin, very fast Java Screen Capture software designed
  for Glow Worm Luciferin firmware.

  Copyright © 2020 - 2026  Davide Perini  (https://github.com/sblantipodi)

  This program is free software: you can redistribute it and/or modify
  it under the terms of the GNU General Public License as published by
  the Free Software Foundation, either version 3 of the License, or
  (at your option) any later version.

  This program is distributed in the hope that it will be useful,
  but WITHOUT ANY WARRANTY; without even the implied warranty of
  MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
  GNU General Public License for more details.

  You should have received a copy of the GNU General Public License
  along with this program.  If not, see <https://www.gnu.org/licenses/>.
*/
package org.dpsoftware.config;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.awt.Color;

/**
 * RGB percentages at full white. Each channel is unchanged through 80% screen
 * intensity, then its post-gamma output is interpolated linearly to this endpoint.
 */
public record HighlightCorrection(int red, int green, int blue) {
    public static final HighlightCorrection NEUTRAL = new HighlightCorrection(100, 100, 100);

    public HighlightCorrection {
        red = Math.clamp(red, 0, 100);
        green = Math.clamp(green, 0, 100);
        blue = Math.clamp(blue, 0, 100);
    }

    @JsonCreator
    public HighlightCorrection(@JsonProperty("red") Integer red, @JsonProperty("green") Integer green,
                               @JsonProperty("blue") Integer blue) {
        this(red == null ? 100 : red, green == null ? 100 : green, blue == null ? 100 : blue);
    }

    public Color apply(Color color, double gamma) {
        if (equals(NEUTRAL)) return color;
        double knee = knee(gamma);
        return apply(color, knee, slope(red, knee), slope(green, knee), slope(blue, knee));
    }

    public Color[] apply(Color[] frame, double gamma) {
        if (equals(NEUTRAL)) return frame;
        double knee = knee(gamma);
        double redSlope = slope(red, knee), greenSlope = slope(green, knee), blueSlope = slope(blue, knee);
        // A capture backend can re-send a frame, so never correct the original in place.
        Color[] corrected = new Color[frame.length];
        for (int i = 0; i < frame.length; i++) corrected[i] = apply(frame[i], knee, redSlope, greenSlope, blueSlope);
        return corrected;
    }

    private static double knee(double gamma) {
        if (!Double.isFinite(gamma) || gamma <= 0) throw new IllegalArgumentException("Gamma must be positive and finite");
        // Pixel 204 is the 8-bit 80% gray reference shown by the calibration UI.
        return 255.0 * Math.pow(204.0 / 255.0, gamma);
    }

    private static double slope(int gain, double knee) {
        return (255.0 * gain / 100.0 - knee) / (255.0 - knee);
    }

    private static int channel(int value, double knee, double slope) {
        return value <= knee ? value : Math.clamp((int) Math.round(knee + (value - knee) * slope), 0, 255);
    }

    private static Color apply(Color color, double knee, double redSlope, double greenSlope, double blueSlope) {
        return new Color(channel(color.getRed(), knee, redSlope), channel(color.getGreen(), knee, greenSlope),
                channel(color.getBlue(), knee, blueSlope), color.getAlpha());
    }
}
