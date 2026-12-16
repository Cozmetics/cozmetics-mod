package io.github.itsarcn.cozmetics.cosmetic;

/**
 * Custom offset and rendering configuration for cosmetic attachments.
 *
 * @param translateY Custom vertical offset in Blockbench units (e.g. 3.3 for helmet-fitted crown).
 * @param translateZ Custom depth offset (back/front).
 * @param scale Custom scale multiplier (default 1.0f).
 * @param staticLighting Whether full-bright / static lighting is requested.
 * @param floating Whether the cosmetic hovers upright without head/body pitch tilt.
 */
public record AttachmentTransform(float translateY, float translateZ, float scale, boolean staticLighting, boolean floating) {
	public static final AttachmentTransform DEFAULT = new AttachmentTransform(0.0f, 0.0f, 1.0f, false, false);

	public AttachmentTransform(float translateY) {
		this(translateY, 0.0f, 1.0f, false, false);
	}

	public AttachmentTransform(float translateY, float scale, boolean staticLighting) {
		this(translateY, 0.0f, scale, staticLighting, false);
	}
}

