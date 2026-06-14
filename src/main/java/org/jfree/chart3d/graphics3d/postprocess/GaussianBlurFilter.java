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
import java.awt.image.ConvolveOp;
import java.awt.image.Kernel;
import java.io.Serializable;
import org.jfree.chart3d.internal.Args;

/**
 * A post-processing filter that applies Gaussian blur to a
 * {@link BufferedImage} using Java 2D's {@link ConvolveOp} and
 * {@link Kernel} API.
 * <p>
 * Gaussian blur is implemented by convolving the image with a Gaussian
 * kernel. For larger blur radii, this filter performs multiple passes
 * with a smaller kernel to approximate the effect while maintaining
 * performance.
 * <p>
 * This filter can be used standalone or as a building block for other
 * filters such as {@link DropShadowFilter} and {@link GlowFilter}.
 *
 * @see PostProcessingFilter
 * @see DropShadowFilter
 * @see GlowFilter
 */
public class GaussianBlurFilter implements PostProcessingFilter {

    private static final long serialVersionUID = 1L;

    private final float radius;

    private final int passes;

    private transient Kernel cachedKernel;

    private transient int cachedKernelRadius;

    /**
     * Creates a new Gaussian blur filter with the specified radius and
     * a single pass.
     *
     * @param radius  the blur radius (must be &gt; 0).
     */
    public GaussianBlurFilter(float radius) {
        this(radius, 1);
    }

    /**
     * Creates a new Gaussian blur filter with the specified radius and
     * number of passes.
     * <p>
     * Multiple passes can be used to approximate a larger blur radius
     * with a smaller kernel size, which improves performance. However,
     * the approximation becomes less accurate as the number of passes
     * increases.
     *
     * @param radius  the blur radius (must be &gt; 0).
     * @param passes  the number of blur passes (must be &gt; 0).
     */
    public GaussianBlurFilter(float radius, int passes) {
        if (radius <= 0f) {
            throw new IllegalArgumentException(
                    "radius must be greater than 0");
        }
        if (passes <= 0) {
            throw new IllegalArgumentException(
                    "passes must be greater than 0");
        }
        this.radius = radius;
        this.passes = passes;
    }

    /**
     * Returns the blur radius.
     *
     * @return The blur radius.
     */
    public float getRadius() {
        return this.radius;
    }

    /**
     * Returns the number of blur passes.
     *
     * @return The number of passes.
     */
    public int getPasses() {
        return this.passes;
    }

    /**
     * Applies Gaussian blur to the source image.
     *
     * @param source  the source image ({@code null} not permitted).
     *
     * @return The blurred image (never {@code null}).
     */
    @Override
    public BufferedImage filter(BufferedImage source) {
        Args.nullNotPermitted(source, "source");
        int kernelRadius = Math.max(1, (int) Math.ceil(this.radius));
        if (this.cachedKernel == null || this.cachedKernelRadius != kernelRadius) {
            this.cachedKernel = createGaussianKernel(kernelRadius);
            this.cachedKernelRadius = kernelRadius;
        }
        int edgeCondition = ConvolveOp.EDGE_NO_OP;
        ConvolveOp convolve = new ConvolveOp(this.cachedKernel, edgeCondition, null);
        BufferedImage current = PostProcessingLayer.createCompatibleImage(
                source, BufferedImage.TYPE_INT_ARGB);
        for (int i = 0; i < this.passes; i++) {
            BufferedImage result = new BufferedImage(current.getWidth(),
                    current.getHeight(), BufferedImage.TYPE_INT_ARGB);
            convolve.filter(current, result);
            current = result;
        }
        return current;
    }

    /**
     * Creates a Gaussian convolution kernel with the specified radius.
     * The kernel is normalized so that all weights sum to 1.0.
     *
     * @param radius  the kernel radius (must be &gt; 0).
     *
     * @return A normalized Gaussian kernel (never {@code null}).
     */
    public static Kernel createGaussianKernel(int radius) {
        if (radius <= 0) {
            throw new IllegalArgumentException(
                    "radius must be greater than 0");
        }
        int size = radius * 2 + 1;
        float sigma = radius / 3.0f;
        float twoSigmaSquare = 2.0f * sigma * sigma;
        float sigmaRoot = (float) Math.sqrt(twoSigmaSquare * Math.PI);
        float[] data = new float[size * size];
        float total = 0.0f;
        int index = 0;
        for (int y = -radius; y <= radius; y++) {
            for (int x = -radius; x <= radius; x++) {
                float distance = (float) (x * x + y * y);
                float value = (float) Math.exp(-distance / twoSigmaSquare)
                        / sigmaRoot;
                data[index++] = value;
                total += value;
            }
        }
        for (int i = 0; i < data.length; i++) {
            data[i] /= total;
        }
        return new Kernel(size, size, data);
    }

    @Override
    public String getName() {
        return "Gaussian Blur (radius=" + this.radius + ", passes="
                + this.passes + ")";
    }
}
