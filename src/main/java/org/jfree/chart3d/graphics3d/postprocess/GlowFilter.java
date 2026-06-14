/* ===========================================================
 * Orson Charts : a 3D chart library for the Java(tm) platform
 * ===========================================================
 * 
 * (C)opyright 2013-present, by David Gilbert.  All rights reserved.
 * 
 * https://github.com/jfree/orson-charts
 * 
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>.
 * 
 * [Oracle and Java are registered trademarks of Oracle and/or its affiliates. 
 * Other names may be trademarks of their respective owners.]
 * 
 * If you do not wish to be bound by the terms of the GPL, an alternative
 * license is available to sponsors (higher tiers only) of the JFree projects.
 * For details, please see visit:
 *
 * https://github.com/sponsors/jfree
 * 
 */

package org.jfree.chart3d.graphics3d.postprocess;

import java.awt.AlphaComposite;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.Serializable;
import org.jfree.chart3d.internal.Args;

/**
 * A post-processing filter that adds a glow (or bloom) effect to a
 * {@link BufferedImage}.
 * <p>
 * The glow effect is implemented by:
 * <ol>
 *   <li>Extracting bright pixels from the source image based on a
 *       luminance threshold</li>
 *   <li>Applying Gaussian blur to the extracted bright pixels</li>
 *   <li>Compositing the blurred glow layer back onto the original
 *       image using additive blending</li>
 * </ol>
 * <p>
 * This creates the illusion that bright areas of the image are
 * "glowing" and emitting light that spreads to surrounding areas.
 *
 * @see PostProcessingFilter
 * @see GaussianBlurFilter
 * @see DropShadowFilter
 */
public class GlowFilter implements PostProcessingFilter {

    private static final long serialVersionUID = 1L;

    private final float blurRadius;

    private final float intensity;

    private final float threshold;

    /**
     * Creates a new glow filter with default settings:
     * 5px blur radius, 0.5 intensity, 0.6 threshold.
     */
    public GlowFilter() {
        this(5.0f, 0.5f, 0.6f);
    }

    /**
     * Creates a new glow filter with the specified settings.
     *
     * @param blurRadius  the blur radius for the glow (must be &gt; 0).
     * @param intensity  the glow intensity (0.0 to 1.0+), values greater
     *     than 1.0 produce an stronger glow effect.
     * @param threshold  the luminance threshold (0.0 to 1.0) for pixels
     *     to contribute to the glow effect.
     */
    public GlowFilter(float blurRadius, float intensity, float threshold) {
        if (blurRadius <= 0f) {
            throw new IllegalArgumentException(
                    "blurRadius must be greater than 0");
        }
        if (intensity < 0.0f) {
            throw new IllegalArgumentException(
                    "intensity must be greater than or equal to 0");
        }
        if (threshold < 0.0f || threshold > 1.0f) {
            throw new IllegalArgumentException(
                    "threshold must be between 0.0 and 1.0");
        }
        this.blurRadius = blurRadius;
        this.intensity = intensity;
        this.threshold = threshold;
    }

    /**
     * Returns the blur radius.
     *
     * @return The blur radius.
     */
    public float getBlurRadius() {
        return this.blurRadius;
    }

    /**
     * Returns the glow intensity.
     *
     * @return The intensity.
     */
    public float getIntensity() {
        return this.intensity;
    }

    /**
     * Returns the luminance threshold.
     *
     * @return The threshold (0.0 to 1.0).
     */
    public float getThreshold() {
        return this.threshold;
    }

    /**
     * Applies the glow effect to the source image.
     *
     * @param source  the source image ({@code null} not permitted).
     *
     * @return The image with glow effect applied (never {@code null}).
     */
    @Override
    public BufferedImage filter(BufferedImage source) {
        Args.nullNotPermitted(source, "source");
        int width = source.getWidth();
        int height = source.getHeight();
        BufferedImage argbSource = PostProcessingLayer.createCompatibleImage(
                source, BufferedImage.TYPE_INT_ARGB);

        BufferedImage glowMask = extractBrightPixels(argbSource);
        GaussianBlurFilter blurFilter = new GaussianBlurFilter(this.blurRadius);
        BufferedImage blurredGlow = blurFilter.filter(glowMask);

        return compositeAdditive(argbSource, blurredGlow);
    }

    /**
     * Extracts pixels from the source image that have a luminance
     * greater than or equal to the configured threshold.
     *
     * @param source  the source image ({@code null} not permitted).
     *
     * @return A new image containing only the bright pixels
     *     (never {@code null}).
     */
    private BufferedImage extractBrightPixels(BufferedImage source) {
        int width = source.getWidth();
        int height = source.getHeight();
        BufferedImage result = new BufferedImage(width, height,
                BufferedImage.TYPE_INT_ARGB);
        int threshold255 = (int) (this.threshold * 255.0f);
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int argb = source.getRGB(x, y);
                int alpha = (argb >>> 24) & 0xFF;
                if (alpha == 0) {
                    continue;
                }
                int r = (argb >> 16) & 0xFF;
                int g = (argb >> 8) & 0xFF;
                int b = argb & 0xFF;
                int luminance = (int) (0.299f * r + 0.587f * g + 0.114f * b);
                if (luminance >= threshold255) {
                    float factor = Math.min(1.0f,
                            (luminance - threshold255)
                                    / Math.max(1.0f, 255.0f - threshold255)
                                    + 0.3f);
                    int glowAlpha = Math.min(255, (int) (alpha * factor));
                    int glowArgb = (glowAlpha << 24) | (r << 16)
                            | (g << 8) | b;
                    result.setRGB(x, y, glowArgb);
                }
            }
        }
        return result;
    }

    /**
     * Composites the glow layer onto the base image using additive
     * (screen-like) blending. Each pixel's RGB channels from the glow
     * layer are scaled by intensity and added to the base pixel's
     * corresponding channels (clamped to 0-255).
     *
     * @param base  the base image ({@code null} not permitted).
     * @param glow  the blurred glow image ({@code null} not permitted).
     *
     * @return A new composited image (never {@code null}).
     */
    private BufferedImage compositeAdditive(BufferedImage base,
            BufferedImage glow) {
        int width = base.getWidth();
        int height = base.getHeight();
        int glowWidth = glow.getWidth();
        int glowHeight = glow.getHeight();
        BufferedImage result = new BufferedImage(width, height,
                BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int baseArgb = base.getRGB(x, y);
                int baseR = (baseArgb >> 16) & 0xFF;
                int baseG = (baseArgb >> 8) & 0xFF;
                int baseB = baseArgb & 0xFF;
                int baseA = (baseArgb >>> 24) & 0xFF;
                int glowR = 0, glowG = 0, glowB = 0, glowA = 0;
                if (x < glowWidth && y < glowHeight) {
                    int glowArgb = glow.getRGB(x, y);
                    glowA = (glowArgb >>> 24) & 0xFF;
                    glowR = (glowArgb >> 16) & 0xFF;
                    glowG = (glowArgb >> 8) & 0xFF;
                    glowB = glowArgb & 0xFF;
                }
                if (glowA > 0) {
                    float alphaFactor = (glowA / 255.0f) * this.intensity;
                    int addR = Math.min(255, baseR + (int) (glowR * alphaFactor));
                    int addG = Math.min(255, baseG + (int) (glowG * alphaFactor));
                    int addB = Math.min(255, baseB + (int) (glowB * alphaFactor));
                    int outArgb = (baseA << 24) | (addR << 16)
                            | (addG << 8) | addB;
                    result.setRGB(x, y, outArgb);
                } else {
                    result.setRGB(x, y, baseArgb);
                }
            }
        }
        return result;
    }

    @Override
    public String getName() {
        return "Glow (blurRadius=" + this.blurRadius
                + ", intensity=" + this.intensity
                + ", threshold=" + this.threshold + ")";
    }
}
