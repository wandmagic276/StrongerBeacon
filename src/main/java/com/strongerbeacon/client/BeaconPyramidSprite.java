package com.strongerbeacon.client;

import com.strongerbeacon.StrongerBeacon;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.resources.Identifier;

/**
 * Standalone 25x22 pyramid illustrations used by the two-page beacon screen.
 *
 * <p>Each entry is an individual transparent PNG under
 * {@code textures/gui/sprites/container/beacon/pyramids/}. Keeping them as
 * named sprites makes future pages able to reuse a level illustration without
 * copying pixels or re-deriving its palette.</p>
 */
public enum BeaconPyramidSprite {
    IRON_FILL_1("iron_fill1"),
    IRON_FILL_2("iron_fill2"),
    IRON_FILL_3("iron_fill3"),
    IRON_FILL_4("iron_fill4"),
    EMERALD_LEVEL_5("emerald_level5"),
    DIAMOND_LEVEL_6("diamond_level6"),
    NETHERITE_DIAMOND_LEVEL_7("netherite2_diamond2_level7"),
    NETHERITE_LEVEL_8("netherite_level8");

    public static final int WIDTH = 25;
    public static final int HEIGHT = 22;

    private final Identifier texture;

    BeaconPyramidSprite(String fileStem) {
        this.texture = Identifier.fromNamespaceAndPath(
                StrongerBeacon.MOD_ID,
                "textures/gui/sprites/container/beacon/pyramids/" + fileStem + ".png");
    }

    public Identifier texture() {
        return this.texture;
    }

    /** Draws the sprite at its native 1:1 pixel scale. */
    public void draw(GuiGraphicsExtractor graphics, int x, int y) {
        graphics.blit(
                GuiPipeline.TEXTURED,
                this.texture,
                x,
                y,
                0.0F,
                0.0F,
                WIDTH,
                HEIGHT,
                WIDTH,
                HEIGHT);
    }
}
