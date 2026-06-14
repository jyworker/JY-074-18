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

import java.awt.image.BufferedImage;
import java.io.Serializable;

/**
 * An interface for post-processing filters that can be applied to a
 * {@link BufferedImage} after the 3D scene has been rendered.
 * <p>
 * Implementations should use Java 2D's {@code BufferedImageOp} and
 * {@code Kernel} APIs to perform image filtering operations.
 *
 * @see PostProcessingLayer
 * @see GaussianBlurFilter
 * @see DropShadowFilter
 * @see GlowFilter
 */
public interface PostProcessingFilter extends Serializable {

    /**
     * Applies the filter to the source image and returns the result.
     * <p>
     * Implementations may return a new {@code BufferedImage} instance or
     * modify the source image in place (though returning a new image is
     * recommended to support filter chaining).
     *
     * @param source  the source image ({@code null} not permitted).
     *
     * @return The filtered image (never {@code null}).
     */
    BufferedImage filter(BufferedImage source);

    /**
     * Returns the display name of this filter (useful for debugging and
     * UI display).
     *
     * @return The filter name (never {@code null}).
     */
    String getName();
}
