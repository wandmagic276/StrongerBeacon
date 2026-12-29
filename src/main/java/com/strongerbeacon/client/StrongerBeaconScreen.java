package com.strongerbeacon.client;

import com.strongerbeacon.StrongerBeacon;
import com.strongerbeacon.beacon.RightMode;
import com.strongerbeacon.beacon.StrongerBeaconMenu;
import com.strongerbeacon.beacon.StrongerBeaconRules;
import com.strongerbeacon.network.SetBeaconEffectsPayload;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.Hud;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.InputWithModifiers;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.BeaconMenu;
import net.minecraft.world.inventory.ContainerListener;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.entity.BeaconBlockEntity;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import org.jspecify.annotations.Nullable;

/**
 * Two-page beacon screen.
 *
 * <p>Page one reproduces vanilla's layout and behavior. Page two adds the
 * upgrade effects, while the left/right selections live in this screen and
 * are shared by both pages. Flipping pages never sends a packet and never
 * clears either selection.</p>
 */
public final class StrongerBeaconScreen extends AbstractContainerScreen<BeaconMenu> {
    private static final int PAGE_COUNT = 2;
    private static final int BACKGROUND_TEXT_COLOR = -2039584;

    private static final Identifier BEACON_LOCATION =
            Identifier.withDefaultNamespace("textures/gui/container/beacon.png");
    private static final Identifier BUTTON_DISABLED_SPRITE =
            Identifier.withDefaultNamespace("container/beacon/button_disabled");
    private static final Identifier BUTTON_SELECTED_SPRITE =
            Identifier.withDefaultNamespace("container/beacon/button_selected");
    private static final Identifier BUTTON_HIGHLIGHTED_SPRITE =
            Identifier.withDefaultNamespace("container/beacon/button_highlighted");
    private static final Identifier BUTTON_SPRITE =
            Identifier.withDefaultNamespace("container/beacon/button");
    private static final Identifier CONFIRM_SPRITE =
            Identifier.withDefaultNamespace("container/beacon/confirm");
    private static final Identifier CANCEL_SPRITE =
            Identifier.withDefaultNamespace("container/beacon/cancel");
    private static final Identifier PREVIOUS_PAGE_TEXTURE =
            Identifier.fromNamespaceAndPath(
                    StrongerBeacon.MOD_ID, "textures/gui/sprites/container/beacon/previous_page.png");
    private static final Identifier NEXT_PAGE_TEXTURE =
            Identifier.fromNamespaceAndPath(
                    StrongerBeacon.MOD_ID, "textures/gui/sprites/container/beacon/next_page.png");

    private static final Component PRIMARY_EFFECT_LABEL =
            Component.translatable("block.minecraft.beacon.primary");
    private static final Component SECONDARY_EFFECT_LABEL =
            Component.translatable("block.minecraft.beacon.secondary");
    /** Matches the dark fill colour of the two top illustration panels. */
    private static final int PYRAMID_PANEL_COLOR = 0xFF212121;

    private final List<BeaconControl> controls = new ArrayList<>();
    private final List<PageButton> pageButtons = new ArrayList<>();
    @Nullable
    private Holder<MobEffect> primary;
    private RightMode rightMode = RightMode.NONE;
    private int page;
    @Nullable
    private ConfirmButton confirmButton;
    @Nullable
    private PageButton previousPageButton;
    @Nullable
    private PageButton nextPageButton;

    public StrongerBeaconScreen(BeaconMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, 230, 219);
        this.primary = menu.getPrimaryEffect();
        this.rightMode = RightMode.byId(((StrongerBeaconMenu) menu).strongerbeacon$getRightMode());
        menu.addSlotListener(new ContainerListener() {
            @Override
            public void slotChanged(AbstractContainerMenu container, int slotIndex, ItemStack itemStack) {
            }

            @Override
            public void dataChanged(AbstractContainerMenu container, int id, int value) {
                StrongerBeaconScreen.this.primary = menu.getPrimaryEffect();
                StrongerBeaconScreen.this.rightMode = RightMode.byId(
                        ((StrongerBeaconMenu) menu).strongerbeacon$getRightMode());
            }
        });
    }

    private <T extends AbstractWidget & BeaconControl> void addControl(T control) {
        this.addRenderableWidget(control);
        this.controls.add(control);
    }

    private void addPageButton(PageButton button) {
        this.addRenderableWidget(button);
        this.pageButtons.add(button);
    }

    @Override
    protected void init() {
        super.init();
        this.controls.clear();
        this.pageButtons.clear();

        // Page one, primary (left) column: verbatim vanilla positions.
        for (int tier = 0; tier <= 2; tier++) {
            int count = BeaconBlockEntity.BEACON_EFFECTS.get(tier).size();
            int totalWidth = count * 22 + (count - 1) * 2;
            for (int c = 0; c < count; c++) {
                Holder<MobEffect> effect = BeaconBlockEntity.BEACON_EFFECTS.get(tier).get(c);
                this.addControl(new EffectButton(
                        this.leftPos + 76 + c * 24 - totalWidth / 2,
                        this.topPos + 22 + tier * 25,
                        effect,
                        0));
            }
        }

        // Page one, secondary (right) column: Regeneration and Level II.
        int rightCount = BeaconBlockEntity.BEACON_EFFECTS.get(3).size() + 1;
        int rightTotalWidth = rightCount * 22 + (rightCount - 1) * 2;
        for (int c = 0; c < rightCount - 1; c++) {
            Holder<MobEffect> effect = BeaconBlockEntity.BEACON_EFFECTS.get(3).get(c);
            RightMode mode = RightMode.byId(c + 1);
            this.addControl(new AuxiliaryButton(
                    this.leftPos + 167 + c * 24 - rightTotalWidth / 2,
                    this.topPos + 47,
                    effect,
                    mode,
                    0));
        }
        this.addControl(new AmplifierButton(
                this.leftPos + 167 + (rightCount - 1) * 24 - rightTotalWidth / 2,
                this.topPos + 47,
                RightMode.AMPLIFIER_II,
                0));

        // Page two, primary column: same centered row layout as vanilla page
        // one. Row 1 has Luck (5), row 2 pairs Hero/Flight (7), row 3 has
        // True Strength (8). Two buttons in a row share 46px centered at +76.
        List<List<Holder<MobEffect>>> pageTwoTiers = StrongerBeaconRules.pageTwoPrimaryTiers();
        for (int row = 0; row < pageTwoTiers.size(); row++) {
            List<Holder<MobEffect>> rowEffects = pageTwoTiers.get(row);
            int count = rowEffects.size();
            int totalWidth = count * 22 + (count - 1) * 2;
            for (int column = 0; column < count; column++) {
                this.addControl(new EffectButton(
                        this.leftPos + 76 + column * 24 - totalWidth / 2,
                        this.topPos + 22 + row * 25,
                        rowEffects.get(column),
                        1));
            }
        }

        // Page two, secondary column: Saturation at level 6 and Level III at level 8.
        this.addControl(new AuxiliaryButton(
                this.leftPos + 144,
                this.topPos + 47,
                MobEffects.SATURATION,
                RightMode.SATURATION,
                1));
        this.addControl(new AmplifierButton(
                this.leftPos + 168,
                this.topPos + 47,
                RightMode.AMPLIFIER_III,
                1));

        this.confirmButton = new ConfirmButton(this.leftPos + 164, this.topPos + 107);
        this.addControl(this.confirmButton);
        this.addControl(new CancelButton(this.leftPos + 190, this.topPos + 107));

        // Page arrows live in the empty left margin beside the inventory slots.
        // The dark panel above contains decorative pyramid art on its left, so
        // placing arrows there would cover that art or the bottom button row.
        this.previousPageButton = new PageButton(this.leftPos + 6, this.topPos + 137, false);
        this.nextPageButton = new PageButton(this.leftPos + 6, this.topPos + 161, true);
        this.addPageButton(this.previousPageButton);
        this.addPageButton(this.nextPageButton);

        this.updateButtons();
    }

    @Override
    public void containerTick() {
        super.containerTick();
        this.updateButtons();
    }

    private int quarterLevels() {
        return Math.max(0, this.menu.getLevels());
    }

    private void updateButtons() {
        int levels = this.quarterLevels();
        for (BeaconControl control : this.controls) {
            control.strongerbeacon$updateStatus(levels, this.page);
        }
        for (PageButton button : this.pageButtons) {
            button.strongerbeacon$updatePageStatus(this.page);
        }
    }

    private void changePage(int newPage) {
        int clamped = Math.max(0, Math.min(PAGE_COUNT - 1, newPage));
        if (clamped == this.page) {
            return;
        }
        // Deliberately do not touch primary or rightMode here.
        this.page = clamped;
        this.updateButtons();
    }

    private static Component withRequirement(
            MutableComponent text, int requiredQuarterLevels, int currentQuarterLevels) {
        if (requiredQuarterLevels > 0 && currentQuarterLevels < requiredQuarterLevels) {
            text.append("\n").append(Component.translatable(
                            "tooltip.strongerbeacon.requires_level",
                            StrongerBeaconRules.formatQuarterLevels(requiredQuarterLevels))
                    .withStyle(ChatFormatting.GRAY));
        }
        return text;
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor graphics) {
        graphics.centeredText(this.font, PRIMARY_EFFECT_LABEL, 62, 10, BACKGROUND_TEXT_COLOR);
        graphics.centeredText(this.font, SECONDARY_EFFECT_LABEL, 169, 10, BACKGROUND_TEXT_COLOR);
        graphics.centeredText(
                this.font,
                Component.translatable("gui.strongerbeacon.page_indicator", this.page + 1, PAGE_COUNT),
                115,
                10,
                BACKGROUND_TEXT_COLOR);
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics) {
        super.extractBackground(graphics);
        int xo = (this.width - this.imageWidth) / 2;
        int yo = (this.height - this.imageHeight) / 2;
        graphics.blit(
                GuiPipeline.TEXTURED,
                BEACON_LOCATION,
                xo,
                yo,
                0.0F,
                0.0F,
                this.imageWidth,
                this.imageHeight,
                256,
                256);
        this.extractPyramidIcons(graphics, xo, yo);
        graphics.item(new ItemStack(Items.NETHERITE_INGOT), xo + 20, yo + 109);
        graphics.item(new ItemStack(Items.EMERALD), xo + 41, yo + 109);
        graphics.item(new ItemStack(Items.DIAMOND), xo + 41 + 22, yo + 109);
        graphics.item(new ItemStack(Items.GOLD_INGOT), xo + 42 + 44, yo + 109);
        graphics.item(new ItemStack(Items.IRON_INGOT), xo + 42 + 66, yo + 109);
    }

    /**
     * The vanilla background has green pyramids baked into it. Mask those four
     * slots first and then draw the approved standalone sprites so material
     * colours, and future page layouts, come from separate icon files.
     */
    private void extractPyramidIcons(GuiGraphicsExtractor graphics, int xo, int yo) {
        maskBakedInPyramid(graphics, xo + 15, yo + 21);
        maskBakedInPyramid(graphics, xo + 15, yo + 46);
        maskBakedInPyramid(graphics, xo + 15, yo + 71);
        maskBakedInPyramid(graphics, xo + 155, yo + 21);

        if (this.page == 0) {
            // Page one keeps the four original slots and fill progress, with
            // filled layers recoloured from emerald green to iron silver-white.
            BeaconPyramidSprite.IRON_FILL_1.draw(graphics, xo + 15, yo + 21);
            BeaconPyramidSprite.IRON_FILL_2.draw(graphics, xo + 15, yo + 46);
            BeaconPyramidSprite.IRON_FILL_3.draw(graphics, xo + 15, yo + 71);
            BeaconPyramidSprite.IRON_FILL_4.draw(graphics, xo + 155, yo + 21);
        } else {
            // Page two: one material-level icon to the left of each primary
            // effect, and one specific icon directly above each auxiliary
            // effect. The right pair sits at X=142 and X=166.
            BeaconPyramidSprite.EMERALD_LEVEL_5.draw(graphics, xo + 15, yo + 21);
            BeaconPyramidSprite.NETHERITE_DIAMOND_LEVEL_7.draw(graphics, xo + 15, yo + 46);
            BeaconPyramidSprite.NETHERITE_LEVEL_8.draw(graphics, xo + 15, yo + 71);
            BeaconPyramidSprite.DIAMOND_LEVEL_6.draw(graphics, xo + 142, yo + 21);
            BeaconPyramidSprite.NETHERITE_LEVEL_8.draw(graphics, xo + 166, yo + 21);
        }
    }

    private static void maskBakedInPyramid(GuiGraphicsExtractor graphics, int x, int y) {
        graphics.fill(
                x,
                y,
                x + BeaconPyramidSprite.WIDTH,
                y + BeaconPyramidSprite.HEIGHT,
                PYRAMID_PANEL_COLOR);
    }

    private interface BeaconControl {
        void strongerbeacon$updateStatus(int quarterLevels, int currentPage);
    }

    private abstract static class BeaconButtonBase extends AbstractButton {
        private boolean selected;

        protected BeaconButtonBase(int x, int y, Component message) {
            super(x, y, 22, 22, message);
        }

        @Override
        protected void extractContents(GuiGraphicsExtractor graphics) {
            Identifier sprite;
            if (!this.active) {
                sprite = BUTTON_DISABLED_SPRITE;
            } else if (this.selected) {
                sprite = BUTTON_SELECTED_SPRITE;
            } else if (this.isHighlighted()) {
                sprite = BUTTON_HIGHLIGHTED_SPRITE;
            } else {
                sprite = BUTTON_SPRITE;
            }
            graphics.blitSprite(GuiPipeline.TEXTURED, sprite, this.getX(), this.getY(), this.width, this.height);
            this.extractIcon(graphics);
        }

        protected abstract void extractIcon(GuiGraphicsExtractor graphics);

        public boolean isSelected() {
            return this.selected;
        }

        public void setSelected(boolean selected) {
            this.selected = selected;
        }

        @Override
        protected void updateWidgetNarration(NarrationElementOutput output) {
            this.defaultButtonNarrationText(output);
        }
    }

    private final class EffectButton extends BeaconButtonBase implements BeaconControl {
        private final Holder<MobEffect> effect;
        private final Identifier iconSprite;
        private final int buttonPage;
        private final int requiredQuarterLevels;

        private EffectButton(int x, int y, Holder<MobEffect> effect, int buttonPage) {
            super(x, y, Component.translatable(effect.value().getDescriptionId()));
            this.effect = effect;
            this.iconSprite = Hud.getMobEffectSprite(effect);
            this.buttonPage = buttonPage;
            this.requiredQuarterLevels = StrongerBeaconRules.requiredQuarterLevelsForPrimary(effect);
            this.setTabOrderGroup(3);
        }

        @Override
        public void onPress(InputWithModifiers input) {
            if (this.isSelected()) {
                return;
            }
            StrongerBeaconScreen screen = StrongerBeaconScreen.this;
            screen.primary = this.effect;
            // Vanilla clears its "Level II" selection when the primary changes.
            // Regeneration and Saturation are independent and stay selected.
            if (screen.rightMode.isAmplifier()) {
                screen.rightMode = RightMode.NONE;
            }
            screen.updateButtons();
        }

        @Override
        protected void extractIcon(GuiGraphicsExtractor graphics) {
            graphics.blitSprite(
                    GuiPipeline.TEXTURED, this.iconSprite, this.getX() + 2, this.getY() + 2, 18, 18);
        }

        @Override
        public void strongerbeacon$updateStatus(int quarterLevels, int currentPage) {
            boolean onPage = currentPage == this.buttonPage;
            this.setVisible(onPage);
            this.active = onPage && quarterLevels >= this.requiredQuarterLevels;
            this.setSelected(this.effect.equals(StrongerBeaconScreen.this.primary));
            MutableComponent tooltip = Component.translatable(this.effect.value().getDescriptionId());
            this.setTooltip(Tooltip.create(
                    withRequirement(tooltip, this.requiredQuarterLevels, quarterLevels)));
        }
    }

    /** An independent right-column effect such as Regeneration or Saturation. */
    private final class AuxiliaryButton extends BeaconButtonBase implements BeaconControl {
        private final Holder<MobEffect> effect;
        private final RightMode mode;
        private final Identifier iconSprite;
        private final int buttonPage;
        private final int requiredQuarterLevels;

        private AuxiliaryButton(
                int x, int y, Holder<MobEffect> effect, RightMode mode, int buttonPage) {
            super(x, y, Component.translatable(effect.value().getDescriptionId()));
            this.effect = effect;
            this.mode = mode;
            this.iconSprite = Hud.getMobEffectSprite(effect);
            this.buttonPage = buttonPage;
            this.requiredQuarterLevels = mode.requiredQuarterLevels();
            this.setTabOrderGroup(6);
        }

        @Override
        public void onPress(InputWithModifiers input) {
            if (this.isSelected()) {
                return;
            }
            StrongerBeaconScreen.this.rightMode = this.mode;
            StrongerBeaconScreen.this.updateButtons();
        }

        @Override
        protected void extractIcon(GuiGraphicsExtractor graphics) {
            graphics.blitSprite(
                    GuiPipeline.TEXTURED, this.iconSprite, this.getX() + 2, this.getY() + 2, 18, 18);
        }

        @Override
        public void strongerbeacon$updateStatus(int quarterLevels, int currentPage) {
            boolean onPage = currentPage == this.buttonPage;
            this.setVisible(onPage);
            this.active = onPage && quarterLevels >= this.requiredQuarterLevels;
            this.setSelected(StrongerBeaconScreen.this.rightMode == this.mode);
            MutableComponent tooltip = Component.translatable(this.effect.value().getDescriptionId());
            this.setTooltip(Tooltip.create(
                    withRequirement(tooltip, this.requiredQuarterLevels, quarterLevels)));
        }
    }

    /**
     * The "II" / "III" toggle. It shows the current primary effect's icon and
     * name, just like vanilla's Level II button, and is only offered while a
     * primary effect is selected.
     */
    private final class AmplifierButton extends BeaconButtonBase implements BeaconControl {
        private final RightMode mode;
        private final int buttonPage;
        private final int requiredQuarterLevels;
        @Nullable
        private Identifier iconSprite;

        private AmplifierButton(int x, int y, RightMode mode, int buttonPage) {
            super(x, y, CommonComponents.EMPTY);
            this.mode = mode;
            this.buttonPage = buttonPage;
            this.requiredQuarterLevels = mode.requiredQuarterLevels();
            this.setTabOrderGroup(6);
        }

        @Override
        public void onPress(InputWithModifiers input) {
            StrongerBeaconScreen screen = StrongerBeaconScreen.this;
            if (this.isSelected() || screen.primary == null) {
                return;
            }
            screen.rightMode = this.mode;
            screen.updateButtons();
        }

        @Override
        protected void extractIcon(GuiGraphicsExtractor graphics) {
            if (this.iconSprite != null) {
                graphics.blitSprite(
                        GuiPipeline.TEXTURED, this.iconSprite, this.getX() + 2, this.getY() + 2, 18, 18);
            }
        }

        @Override
        public void strongerbeacon$updateStatus(int quarterLevels, int currentPage) {
            StrongerBeaconScreen screen = StrongerBeaconScreen.this;
            boolean onPage = currentPage == this.buttonPage;
            boolean hasPrimary = screen.primary != null;
            this.setVisible(onPage && hasPrimary);
            this.active = onPage && hasPrimary && quarterLevels >= this.requiredQuarterLevels;
            this.setSelected(hasPrimary && screen.rightMode == this.mode);
            if (!hasPrimary) {
                this.iconSprite = null;
                return;
            }

            this.iconSprite = Hud.getMobEffectSprite(screen.primary);
            String roman = this.mode == RightMode.AMPLIFIER_II ? " II" : " III";
            MutableComponent tooltip = Component.translatable(
                    screen.primary.value().getDescriptionId()).append(roman);
            this.setTooltip(Tooltip.create(
                    withRequirement(tooltip, this.requiredQuarterLevels, quarterLevels)));
        }
    }

    private final class ConfirmButton extends BeaconButtonBase implements BeaconControl {
        private ConfirmButton(int x, int y) {
            super(x, y, CommonComponents.GUI_DONE);
            this.setTooltip(Tooltip.create(CommonComponents.GUI_DONE));
            this.setTabOrderGroup(7);
        }

        @Override
        public void onPress(InputWithModifiers input) {
            StrongerBeaconScreen screen = StrongerBeaconScreen.this;
            if (screen.primary == null) {
                return;
            }
            ClientPacketDistributor.sendToServer(new SetBeaconEffectsPayload(
                    Optional.of(screen.primary), screen.rightMode.id()));
            Objects.requireNonNull(screen.minecraft.player).closeContainer();
        }

        @Override
        protected void extractIcon(GuiGraphicsExtractor graphics) {
            graphics.blitSprite(
                    GuiPipeline.TEXTURED, CONFIRM_SPRITE, this.getX() + 2, this.getY() + 2, 18, 18);
        }

        @Override
        public void strongerbeacon$updateStatus(int quarterLevels, int currentPage) {
            StrongerBeaconScreen screen = StrongerBeaconScreen.this;
            this.active = screen.menu.hasPayment()
                    && screen.primary != null
                    && StrongerBeaconRules.isValidSelection(screen.primary, screen.rightMode, quarterLevels);
        }
    }

    private final class CancelButton extends BeaconButtonBase implements BeaconControl {
        private CancelButton(int x, int y) {
            super(x, y, CommonComponents.GUI_CANCEL);
            this.setTooltip(Tooltip.create(CommonComponents.GUI_CANCEL));
            this.setTabOrderGroup(7);
        }

        @Override
        public void onPress(InputWithModifiers input) {
            Objects.requireNonNull(StrongerBeaconScreen.this.minecraft.player).closeContainer();
        }

        @Override
        protected void extractIcon(GuiGraphicsExtractor graphics) {
            graphics.blitSprite(
                    GuiPipeline.TEXTURED, CANCEL_SPRITE, this.getX() + 2, this.getY() + 2, 18, 18);
        }

        @Override
        public void strongerbeacon$updateStatus(int quarterLevels, int currentPage) {
        }
    }

    private final class PageButton extends BeaconButtonBase {
        private final boolean forward;

        private PageButton(int x, int y, boolean forward) {
            super(x, y, Component.translatable(forward
                    ? "gui.strongerbeacon.next_page"
                    : "gui.strongerbeacon.previous_page"));
            this.forward = forward;
            this.setTooltip(Tooltip.create(this.getMessage()));
            this.setTabOrderGroup(8);
        }

        @Override
        public void onPress(InputWithModifiers input) {
            StrongerBeaconScreen.this.changePage(
                    StrongerBeaconScreen.this.page + (this.forward ? 1 : -1));
        }

        @Override
        protected void extractIcon(GuiGraphicsExtractor graphics) {
            graphics.blit(
                    GuiPipeline.TEXTURED,
                    this.forward ? NEXT_PAGE_TEXTURE : PREVIOUS_PAGE_TEXTURE,
                    this.getX() + 2,
                    this.getY() + 2,
                    0.0F,
                    0.0F,
                    18,
                    18,
                    18,
                    18);
        }

        public void strongerbeacon$updatePageStatus(int currentPage) {
            this.active = this.forward ? currentPage < PAGE_COUNT - 1 : currentPage > 0;
        }
    }
}
