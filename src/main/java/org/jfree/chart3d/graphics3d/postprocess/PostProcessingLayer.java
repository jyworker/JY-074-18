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
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import org.jfree.chart3d.internal.Args;

/**
 * A post-processing layer that manages a chain of {@link PostProcessingFilter}
 * instances to be applied to a rendered 3D scene.
 * <p>
 * This layer is designed to be integrated into the Chart3D rendering pipeline.
 * After the 3D scene is rendered to a {@link BufferedImage}, the
 * {@link #process(BufferedImage)} method applies all registered filters in
 * order, with each filter's output serving as input to the next filter.
 * <p>
 * Filters can be added, removed, and reordered as needed. The layer supports
 * an enable/disable flag to quickly toggle post-processing on and off.
 *
 * @see PostProcessingFilter
 * @see GaussianBlurFilter
 * @see DropShadowFilter
 * @see GlowFilter
 */
public class PostProcessingLayer implements Serializable {

    private static final long serialVersionUID = 1L;

    private final List<PostProcessingFilter> filters;

    private boolean enabled;

    /**
     * Creates a new, empty post-processing layer with no filters and
     * processing enabled by default.
     */
    public PostProcessingLayer() {
        this.filters = new ArrayList<>();
        this.enabled = true;
    }

    /**
     * Returns {@code true} if post-processing is enabled, and {@code false}
     * otherwise. When disabled, {@link #process(BufferedImage)} returns the
     * source image unchanged.
     *
     * @return A boolean.
     */
    public boolean isEnabled() {
        return this.enabled;
    }

    /**
     * Enables or disables post-processing.
     *
     * @param enabled  the new flag value.
     */
    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    /**
     * Returns the number of filters in the chain.
     *
     * @return The filter count.
     */
    public int getFilterCount() {
        return this.filters.size();
    }

    /**
     * Returns an unmodifiable view of the filter chain.
     *
     * @return The filter list (never {@code null}).
     */
    public List<PostProcessingFilter> getFilters() {
        return Collections.unmodifiableList(this.filters);
    }

    /**
     * Returns the filter at the specified index in the chain.
     *
     * @param index  the filter index (zero-based).
     *
     * @return The filter at the given index.
     *
     * @throws IndexOutOfBoundsException if the index is out of range.
     */
    public PostProcessingFilter getFilter(int index) {
        return this.filters.get(index);
    }

    /**
     * Adds a filter to the end of the processing chain.
     *
     * @param filter  the filter to add ({@code null} not permitted).
     *
     * @return {@code this} (for method chaining).
     */
    public PostProcessingLayer addFilter(PostProcessingFilter filter) {
        Args.nullNotPermitted(filter, "filter");
        this.filters.add(filter);
        return this;
    }

    /**
     * Inserts a filter at the specified position in the processing chain.
     *
     * @param index  the position at which to insert the filter.
     * @param filter  the filter to insert ({@code null} not permitted).
     *
     * @return {@code this} (for method chaining).
     *
     * @throws IndexOutOfBoundsException if the index is out of range.
     */
    public PostProcessingLayer addFilter(int index, PostProcessingFilter filter) {
        Args.nullNotPermitted(filter, "filter");
        this.filters.add(index, filter);
        return this;
    }

    /**
     * Removes the specified filter from the processing chain.
     *
     * @param filter  the filter to remove ({@code null} not permitted).
     *
     * @return {@code true} if the filter was found and removed,
     *         {@code false} otherwise.
     */
    public boolean removeFilter(PostProcessingFilter filter) {
        Args.nullNotPermitted(filter, "filter");
        return this.filters.remove(filter);
    }

    /**
     * Removes the filter at the specified position from the processing chain.
     *
     * @param index  the index of the filter to remove.
     *
     * @return The removed filter.
     *
     * @throws IndexOutOfBoundsException if the index is out of range.
     */
    public PostProcessingFilter removeFilter(int index) {
        return this.filters.remove(index);
    }

    /**
     * Removes all filters from the processing chain.
     */
    public void clearFilters() {
        this.filters.clear();
    }

    /**
     * Processes the source image by applying all filters in the chain in
     * order. If the layer is disabled or no filters are registered, the
     * source image is returned unchanged.
     * <p>
     * Each filter's output image serves as the input to the next filter in
     * the chain.
     *
     * @param source  the source image ({@code null} not permitted).
     *
     * @return The processed image (never {@code null}).
     */
    public BufferedImage process(BufferedImage source) {
        Args.nullNotPermitted(source, "source");
        if (!this.enabled || this.filters.isEmpty()) {
            return source;
        }
        BufferedImage current = source;
        for (PostProcessingFilter filter : this.filters) {
            current = filter.filter(current);
        }
        return current;
    }

    /**
     * Creates a copy of the source image with the specified image type.
     * This is a utility method that may be used by filters when creating
     * intermediate images.
     *
     * @param source  the source image ({@code null} not permitted).
     * @param imageType  the desired image type (e.g.,
     *     {@code BufferedImage.TYPE_INT_ARGB}).
     *
     * @return A new {@code BufferedImage} containing the contents of the
     *     source image (never {@code null}).
     */
    public static BufferedImage createCompatibleImage(BufferedImage source, 
            int imageType) {
        Args.nullNotPermitted(source, "source");
        BufferedImage result = new BufferedImage(source.getWidth(),
                source.getHeight(), imageType);
        Graphics2D g2 = result.createGraphics();
        try {
            g2.setComposite(AlphaComposite.Src);
            g2.drawImage(source, 0, 0, null);
        } finally {
            g2.dispose();
        }
        return result;
    }
}
