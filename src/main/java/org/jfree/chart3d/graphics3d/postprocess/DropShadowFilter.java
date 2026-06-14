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
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.Serializable;
import org.jfree.chart3d.internal.Args;

/**
 * A post-processing filter that adds a drop shadow to a
 * {@link BufferedImage}.
 * <p>
 * The drop shadow effect is implemented by:
 * <ol>
 *   <li>Extracting the alpha channel of the source image and tinting it
 *       with the shadow color to create a shadow mask</li>
 *   <li>Applying Gaussian blur to the shadow mask</li>
 *   <li>Drawing the blurred shadow mask at an offset onto a new image</li>
 *   <li>Drawing the original source image on top of the shadow</li>
 * </ol>
 * <p>
 * The resulting image will be larger than the source image to accommodate
 * the shadow blur and offset.
 *
 * @see PostProcessingFilter
 * @see GaussianBlurFilter
 * @see GlowFilter
 */
public class DropShadowFilter implements PostProcessingFilter {

    private static final long serialVersionUID = 1L;

    private final int offsetX;

    private final int offsetY;

    private final float blurRadius;

    private final Color shadowColor;

    private final float opacity;

    /**
     * Creates a new drop shadow filter with default settings:
     * 4px offset, 5px blur radius, black shadow color, 60% opacity.
     */
    public DropShadowFilter() {
        this(4, 4, 5.0f, Color.BLACK, 0.6f);
    }

    /**
     * Creates a new drop shadow filter with the specified settings.
     *
     * @param offsetX  the horizontal shadow offset in pixels.
     * @param offsetY  the vertical shadow offset in pixels.
     * @param blurRadius  the blur radius for the shadow (must be &gt; 0).
     * @param shadowColor  the shadow color ({@code null} not permitted).
     * @param opacity  the shadow opacity (0.0 to 1.0).
     */
    public DropShadowFilter(int offsetX, int offsetY, float blurRadius,
            Color shadowColor, float opacity) {
        Args.nullNotPermitted(shadowColor, "shadowColor");
        if (blurRadius <= 0f) {
            throw new IllegalArgumentException(
                    "blurRadius must be greater than 0");
        }
        if (opacity < 0.0f || opacity > 1.0f) {
            throw new IllegalArgumentException(
                    "opacity must be between 0.0 and 1.0");
        }
        this.offsetX = offsetX;
        this.offsetY = offsetY;
        this.blurRadius = blurRadius;
        this.shadowColor = shadowColor;
        this.opacity = opacity;
    }

    /**
     * Returns the horizontal shadow offset.
     *
     * @return The x-offset in pixels.
     */
    public int getOffsetX() {
        return this.offsetX;
    }

    /**
     * Returns the vertical shadow offset.
     *
     * @return The y-offset in pixels.
     */
    public int getOffsetY() {
        return this.offsetY;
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
     * Returns the shadow color.
     *
     * @return The shadow color (never {@code null}).
     */
    public Color getShadowColor() {
        return this.shadowColor;
    }

    /**
     * Returns the shadow opacity.
     *
     * @return The opacity (0.0 to 1.0).
     */
    public float getOpacity() {
        return this.opacity;
    }

    /**
     * Applies the drop shadow effect to the source image.
     * <p>
     * The resulting image will be larger than the source to accommodate
     * the shadow. The padding size is calculated from the blur radius
     * and offsets.
     *
     * @param source  the source image ({@code null} not permitted).
     *
     * @return The image with drop shadow applied (never {@code null}).
     */
    @Override
    public BufferedImage filter(BufferedImage source) {
        Args.nullNotPermitted(source, "source");
        int srcWidth = source.getWidth();
        int srcHeight = source.getHeight();
        int padding = (int) Math.ceil(this.blurRadius) * 2;
        int extraX = Math.max(0, this.offsetX) + padding;
        int extraY = Math.max(0, this.offsetY) + padding;
        int destWidth = srcWidth + extraX + padding;
        int destHeight = srcHeight + extraY + padding;
        int shadowX = padding + Math.max(0, this.offsetX);
        int shadowY = padding + Math.max(0, this.offsetY);
        int sourceX = padding;
        int sourceY = padding;

        BufferedImage shadowMask = createShadowMask(source, shadowColor);
        GaussianBlurFilter blurFilter = new GaussianBlurFilter(this.blurRadius);
        BufferedImage blurredShadow = blurFilter.filter(shadowMask);

        BufferedImage result = new BufferedImage(destWidth, destHeight,
                BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = result.createGraphics();
        try {
            g2.setComposite(AlphaComposite.getInstance(
                    AlphaComposite.SRC_OVER, this.opacity));
            g2.drawImage(blurredShadow, shadowX, shadowY, null);
            g2.setComposite(AlphaComposite.SrcOver);
            g2.drawImage(source, sourceX, sourceY, null);
        } finally {
            g2.dispose();
        }
        return result;
    }

    /**
     * Creates a shadow mask from the source image. The mask has the same
     * alpha channel as the source, but all pixels are tinted with the
     * specified shadow color. The mask image is padded to accommodate
     * blur later.
     *
     * @param source  the source image ({@code null} not permitted).
     * @param color  the shadow color ({@code null} not permitted).
     *
     * @return A new image representing the shadow mask (never {@code null}).
     */
    private static BufferedImage createShadowMask(BufferedImage source,
            Color color) {
        int width = source.getWidth();
        int height = source.getHeight();
        int padding = 20;
        BufferedImage mask = new BufferedImage(width + padding * 2,
                height + padding * 2, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = mask.createGraphics();
        try {
            g2.setComposite(AlphaComposite.Src);
            g2.setColor(color);
            int srcAlpha = color.getAlpha();
            for (int y = 0; y < height; y++) {
                for (int x = 0; x < width; x++) {
                    int argb = source.getRGB(x, y);
                    int alpha = (argb >>> 24) & 0xFF;
                    if (alpha > 0) {
                        int combinedAlpha = (int) (alpha
                                * (srcAlpha / 255.0));
                        int maskArgb = (combinedAlpha << 24)
                                | (color.getRed() << 16)
                                | (color.getGreen() << 8)
                                | color.getBlue();
                        mask.setRGB(x + padding, y + padding, maskArgb);
                    }
                }
            }
        } finally {
            g2.dispose();
        }
        return mask;
    }

    @Override
    public String getName() {
        return "Drop Shadow (offsetX=" + this.offsetX
                + ", offsetY=" + this.offsetY
                + ", blurRadius=" + this.blurRadius
                + ", opacity=" + this.opacity + ")";
    }
}
