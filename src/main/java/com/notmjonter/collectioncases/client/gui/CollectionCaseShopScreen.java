package com.notmjonter.collectioncases.client.gui;

import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.Comparator;
import java.util.List;
import java.util.Locale;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import net.minecraft.Util;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import com.notmjonter.collectioncases.registry.ModSounds;

import com.notmjonter.collectioncases.network.PurchaseCasePayload;
import com.notmjonter.collectioncases.registry.ModDataComponents;
import com.notmjonter.collectioncases.registry.ModItems;
import com.notmjonter.collectioncases.shop.CollectionShopEntry;
import com.notmjonter.collectioncases.shop.ShopTab;
import net.minecraft.core.registries.BuiltInRegistries;
import com.notmjonter.collectioncases.network.PurchaseResultPayload;
import com.notmjonter.collectioncases.CollectionCases;
import com.notmjonter.collectioncases.compat.MCPSkinsCompat;
import com.notmjonter.collectioncases.client.ClientSkinPreviewHelper;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import org.minechestplate.mcpskins.skin.SkinAttachment;


public class CollectionCaseShopScreen extends Screen implements PurchaseResultReceiver {

	private static final int LIST_MAX_WIDTH = 760;
	private static final int LIST_SIDE_MARGIN = 20;
	private static final int ENTRY_HEIGHT = 84;
	private static final int ENTRY_GAP = 6;
    private static final int TAB_Y = 32;
    private static final int TAB_WIDTH = 90;
    private static final int TAB_HEIGHT = 20;
    private static final int TAB_GAP = 6;

	private static final int BUTTON_WIDTH = 76;
	private static final int BUTTON_HEIGHT = 18;

	private static final int ICON_PADDING = 10;
	private static final int CONTENT_PADDING = 14;
	
	
	private static final int HEADER_HEIGHT = 84;
	private static final int BOTTOM_MARGIN = 14;
	
	private static final float REFERENCE_WIDTH = 640.0F;
	private static final float REFERENCE_HEIGHT = 342.0F;

	private static final float CLOSE_BUTTON_SIZE = 10.0F;
	private static final float CLOSE_BUTTON_RIGHT = 28.0F;
	private static final float CLOSE_BUTTON_TOP = 7.0F;
	
	private boolean playedOpenSound = false;
	
	private static final float ICON_FLIP_MS =
	        180.0F;

	private static final long SKIN_FRAME_MS =
	        700L;
	
	private static int getRarityOrder(
	        String rarityId
	) {

	    if (rarityId == null) {
	        return 999;
	    }

	    return switch (
	            rarityId.toLowerCase(
	                    Locale.ROOT
	            )
	    ) {

	        case "common" ->
	                0;

	        case "uncommon" ->
	                1;

	        case "rare" ->
	                2;

	        case "epic" ->
	                3;

	        case "legendary" ->
	                4;

	        default ->
	                999;
	    };
	}


	private static class IconFlipState {

	    float progress =
	            0.0F;

	    long lastUpdate =
	            Util.getMillis();

	    long hoverStart =
	            Util.getMillis();

	    boolean wasHovered =
	            false;
	}


	private final Map<String, IconFlipState>
	        iconFlipStates =
	        new HashMap<>();

    
    private static final long PURCHASE_FEEDBACK_MS = 700L;
    private final Map<String, PurchaseFeedback>
            purchaseFeedback =
            new HashMap<>();

    private final Set<String> hoveredButtons =
            new HashSet<>();

    private final Set<String> hoveredButtonsThisFrame =
            new HashSet<>();
    
    private final Map<String, List<MCPSkinsCompat.SkinInfo>>
    collectionSkinCache =
    new HashMap<>();

private boolean firstOpeningFrame = true;
    private final Map<String, ItemStack> caseIconCache = new HashMap<>();
    private final Map<String, List<String>> collectionSkinIds = new HashMap<>();
    
    private CollectionShopEntry hoveredBuyEntry =
            null;
    private final PurchaseCostPopup costPopup =
            new PurchaseCostPopup();
    
    private static final long OPEN_ANIMATION_MS = 180L;
    private static final long CLOSE_ANIMATION_MS = 100L;

    private static final float CLOSED_SCALE = 0.94F;

    private long animationStartTime =
            Util.getMillis();

    private boolean closing =
            false;


    private record PurchaseFeedback(
            byte result,
            long expiresAt
    ) {
    }
    private static final ResourceLocation BACKGROUND_TEXTURE =
            ResourceLocation.fromNamespaceAndPath(
                    CollectionCases.MOD_ID,
                    "textures/gui/case_shop_background.png"
            );

    private List<CollectionShopEntry> entries;
    private final List<ShopTab> tabs;
    private final Map<String, List<CollectionShopEntry>> entriesByTab;
    private final Map<String, ItemStack> shopItemCache = new HashMap<>();
    private boolean sortByPrice;
    private boolean sortDescending;
    private int selectedTab;
    private int firstVisibleTab;
    private final int[] tabScrollOffsets;

    private final Map<CollectionShopEntry, Component> titleCache = new HashMap<>();
    private record DescriptionKey(String text, int width) {}
    private final Map<DescriptionKey, List<FormattedCharSequence>> descriptionCache = new HashMap<>();
    private int scrollOffset = 0;
    private final SmoothScroll smoothScroll = new SmoothScroll();
    private int renderedScroll;
    
    public CollectionCaseShopScreen(
            List<CollectionShopEntry> entries,
            List<ShopTab> tabs
    ) {

        super(
                Component.translatable("block.collectioncases.armory_computer")
        );

        this.tabs = tabs.stream()
                .filter(tab -> !tab.id().equals(ShopTab.MISC)
                        || entries.stream().anyMatch(entry -> entry.tab().equals(ShopTab.MISC)))
                .toList();
        tabScrollOffsets = new int[this.tabs.size()];
        entriesByTab = entries.stream().collect(java.util.stream.Collectors.groupingBy(CollectionShopEntry::tab));
        entriesByTab.replaceAll((tab, listings) -> listings.stream()
                .sorted(Comparator.comparing(entry -> entry.title().isBlank() ? entry.collection() : entry.title(),
                        String.CASE_INSENSITIVE_ORDER)).toList());
        selectedTab = 0;
        for (int i = 0; i < this.tabs.size(); i++) {
            if (this.tabs.get(i).id().equals(ShopTab.CASES)) {
                selectedTab = i;
            }
        }
        this.entries = this.tabs.isEmpty() ? List.of() : entriesByTab.getOrDefault(this.tabs.get(selectedTab).id(), List.of());
        firstVisibleTab = selectedTab;

    }


    @Override
    protected void init() {
    	
        titleCache.clear();
        descriptionCache.clear();
        sortListings();
        scrollOffset =
                Mth.clamp(
                        scrollOffset,
                        0,
                        getMaxScroll()
                );
        if (!playedOpenSound) {

            playedOpenSound =
                    true;

            playShopOpenSound();
        }
    }


    @Override
    public void renderBackground(
            GuiGraphics guiGraphics,
            int mouseX,
            int mouseY,
            float partialTick
    ) {

        // Disable the vanilla GUI blur.
    }


    @Override
    public void render(
            GuiGraphics guiGraphics,
            int mouseX,
            int mouseY,
            float partialTick
    ) {
    	
        if (firstOpeningFrame) {
            animationStartTime = Util.getMillis();
            firstOpeningFrame = false;
        }
        if (!closing && Util.getMillis() - animationStartTime >= OPEN_ANIMATION_MS) {
            ClientSkinPreviewHelper.prepareNext(minecraft.level);
        }
        renderedScroll = smoothScroll.update(scrollOffset, getMaxScroll());
        hoveredButtonsThisFrame.clear();

        hoveredBuyEntry =
                null;
        float animationScale =
                getAnimatedScale();

        float animationYOffset =
                getAnimatedYOffset();


        guiGraphics.pose().pushPose();

        guiGraphics.pose().translate(
                width / 2.0F,
                height / 2.0F + animationYOffset,
                0.0F
        );

        guiGraphics.pose().scale(
                animationScale,
                animationScale,
                1.0F
        );

        guiGraphics.pose().translate(
                -width / 2.0F,
                -height / 2.0F,
                0.0F
        );

        guiGraphics.blit(
                BACKGROUND_TEXTURE,
                0,
                0,
                width,
                height,
                0.0F,
                0.0F,
                1920,
                1080,
                1920,
                1080
        );
        


        guiGraphics.drawCenteredString(
                font,
                Component.translatable("block.collectioncases.armory_computer"),
                width / 2,
                16,
                0xFFFFFF
        );
        renderCloseButton(
                guiGraphics,
                mouseX,
                mouseY
        );
        


        renderTabs(guiGraphics, mouseX, mouseY);
        renderSorting(guiGraphics, mouseX, mouseY);

        renderCollectionList(
                guiGraphics,
                mouseX,
                mouseY
        );
        
        hoveredButtons.clear();

        hoveredButtons.addAll(
                hoveredButtonsThisFrame
        );


        super.render(
                guiGraphics,
                mouseX,
                mouseY,
                partialTick
        );
        
        if (hoveredBuyEntry != null) {

            guiGraphics.pose().pushPose();

            // Draw the price popup above the shop.
            guiGraphics.pose().translate(
                    0.0F,
                    0.0F,
                    400.0F
            );


            costPopup.render(
                    guiGraphics,
                    font,
                    width,
                    height,
                    hoveredBuyEntry.price(),
                    mouseX,
                    mouseY
            );


            guiGraphics.pose().popPose();
        }
    }
    
    private void renderCollectionIcon(
            GuiGraphics guiGraphics,
            CollectionShopEntry entry,
            int x,
            int y,
            int size,
            boolean hovered
    ) {

        if (!entry.isCase()) {
            renderNormalCollectionIcon(guiGraphics, entry, x, y, size);
            return;
        }

        IconFlipState state =
                iconFlipStates.computeIfAbsent(
                        entry.collection(),
                        key -> new IconFlipState()
                );


        long now =
                Util.getMillis();

        long delta =
                Math.min(
                        50L,
                        now - state.lastUpdate
                );

        state.lastUpdate =
                now;


        if (hovered
                && !state.wasHovered) {

            state.hoverStart =
                    now;
        }

        state.wasHovered =
                hovered;


        float movement =
                delta / ICON_FLIP_MS;


        if (hovered) {

            state.progress =
                    Mth.clamp(
                            state.progress + movement,
                            0.0F,
                            1.0F
                    );

        } else {

            state.progress =
                    Mth.clamp(
                            state.progress - movement,
                            0.0F,
                            1.0F
                    );
        }


        float flipScale =
                Math.abs(
                        (float) Math.cos(
                                state.progress
                                        * Math.PI
                        )
                );


        boolean showSkin =
                state.progress >= 0.5F;


        guiGraphics.pose().pushPose();

        guiGraphics.pose().translate(
                x + size / 2.0F,
                y + size / 2.0F,
                0.0F
        );

        guiGraphics.pose().scale(
                flipScale,
                1.0F,
                1.0F
        );

        guiGraphics.pose().translate(
                -(x + size / 2.0F),
                -(y + size / 2.0F),
                0.0F
        );


        if (showSkin) {

            renderFlipbookSkinIcon(
                    guiGraphics,
                    entry,
                    x,
                    y,
                    size,
                    state.hoverStart,
                    now
            );

        } else {

            renderNormalCollectionIcon(
                    guiGraphics,
                    entry,
                    x,
                    y,
                    size
            );
        }


        guiGraphics.pose().popPose();
    }
    
    private void renderCollectionList(
            GuiGraphics guiGraphics,
            int mouseX,
            int mouseY
    ) {

        int listWidth =
                getListWidth();

        int listX =
                (width - listWidth)
                        / 2;

        int viewportTop =
                HEADER_HEIGHT;

        int viewportBottom =
                height - BOTTOM_MARGIN;


        guiGraphics.enableScissor(
                0,
                viewportTop,
                width,
                viewportBottom
        );


        for (int i = 0; i < entries.size(); i++) {

            CollectionShopEntry entry =
                    entries.get(i);


            int entryY = HEADER_HEIGHT + getEntryOffset(i) - renderedScroll;




            if (entryY + ENTRY_HEIGHT < viewportTop
                    || entryY > viewportBottom) {

                continue;
            }


            renderListing(
                    guiGraphics,
                    entry,
                    listX,
                    entryY,
                    listWidth,
                    mouseX,
                    mouseY >= viewportTop && mouseY < viewportBottom ? mouseY : -1
            );
        }


        if (entries.isEmpty()) {
            guiGraphics.drawCenteredString(font, Component.translatable("shop.collectioncases.empty_tab"),
                    width / 2, viewportTop + 24, 0xFFB8B8B8);
        }
        guiGraphics.disableScissor();
    }
    
    private int getListWidth() {

        return Math.min(
                LIST_MAX_WIDTH,
                width
                        - LIST_SIDE_MARGIN
                        * 2
        );
    }
    
    private ItemStack createCaseStack(
            CollectionShopEntry entry
    ) {

        ItemStack stack =
                new ItemStack(
                        ModItems.COLLECTION_CASE.get()
                );

        stack.set(
                ModDataComponents.COLLECTION.get(),
                entry.collection()
        );

        stack.set(
                ModDataComponents.CASE_COLOR.get(),
                entry.caseColor()
        );

        return stack;
    }
    
    private void renderListing(
            GuiGraphics guiGraphics,
            CollectionShopEntry entry,
            int x,
            int y,
            int listingWidth,
            int mouseX,
            int mouseY
    ) {

        boolean hovered =
                isInside(
                        mouseX,
                        mouseY,
                        x,
                        y,
                        listingWidth,
                        ENTRY_HEIGHT
                );
        
        boolean unavailable =
                entry.price() <= 0;


        // Highlight the hovered listing.
        guiGraphics.fill(
                x,
                y,
                x + listingWidth,
                y + ENTRY_HEIGHT,
                hovered
                        ? 0xE02A2A2A
                        : 0xD81C1C1C
        );


        // Use the collection color for the accent strip.
        guiGraphics.fill(
                x,
                y,
                x + 3,
                y + ENTRY_HEIGHT,
                0xFF000000
                        | entry.caseColor()
        );


        int iconSize =
                ENTRY_HEIGHT - ICON_PADDING * 2;

        int iconX =
                x + CONTENT_PADDING;

        int iconY =
                y + ICON_PADDING;

        renderCollectionIcon(
                guiGraphics,
                entry,
                iconX,
                iconY,
                iconSize,
                hovered
        );

        int textX =
                iconX + iconSize + 14;

        int actionX =
                x + listingWidth
                        - BUTTON_WIDTH
                        - CONTENT_PADDING;

        int textWidth =
                Math.max(
                        40,
                        actionX - textX - 12
                );


        Component title =
                getEntryTitle(entry);

        float titleScale =
                1.2F;

        guiGraphics.pose().pushPose();

        guiGraphics.pose().translate(
                textX,
                y + 10,
                0.0F
        );

        guiGraphics.pose().scale(
                titleScale,
                titleScale,
                1.0F
        );

        guiGraphics.drawString(
                font,
                title,
                0,
                0,
                0xFFFFFF,
                false
        );

        guiGraphics.pose().popPose();


        renderDescription(
                guiGraphics,
                entry,
                textX,
                y + 31,
                textWidth
        );

        if (entry.isCase()) {
            renderOwnership(guiGraphics, entry, textX, y + 61);
        } else {
            guiGraphics.drawString(font, Component.translatable("shop.collectioncases.quantity", entry.count()),
                    textX, y + 61, 0xFFB8B8B8, false);
        }


        float priceScale =
                1.2F;

        guiGraphics.pose().pushPose();

        guiGraphics.pose().translate(
                actionX + BUTTON_WIDTH / 2.0F,
                y + 10,
                0.0F
        );

        guiGraphics.pose().scale(
                priceScale,
                priceScale,
                1.0F
        );
        
        Component priceText =
                unavailable
                        ? Component.literal("N/A")
                        : Component.literal(
                                "$" + entry.price()
                        );

        guiGraphics.drawCenteredString(
                font,
                priceText,
                0,
                0,
                0xFFD86B
        );

        guiGraphics.pose().popPose();


        int previewY =
                y + 26;

        int buyY =
                y + 50;


        if (entry.isCase()) {
        boolean previewHovered =
                isInside(
                        mouseX,
                        mouseY,
                        actionX,
                        previewY,
                        BUTTON_WIDTH,
                        BUTTON_HEIGHT
                );


        trackButtonHover(
                "preview:" + entry.collection(),
                previewHovered
        );


        guiGraphics.fill(
                actionX,
                previewY,
                actionX + BUTTON_WIDTH,
                previewY + BUTTON_HEIGHT,
                previewHovered
                        ? 0xFF505050
                        : 0xFF383838
        );


        guiGraphics.drawCenteredString(
                font,
                "Preview",
                actionX + BUTTON_WIDTH / 2,
                previewY + 6,
                0xFFFFFF
        );

        }

        boolean buyHovered =
                isInside(
                        mouseX,
                        mouseY,
                        actionX,
                        buyY,
                        BUTTON_WIDTH,
                        BUTTON_HEIGHT
                );


        if (buyHovered
                && !unavailable) {

            hoveredBuyEntry =
                    entry;
        }


        if (!unavailable) {

            trackButtonHover(
                    "buy:" + entry.collection(),
                    buyHovered
            );
        }


        PurchaseFeedback feedback =
                getPurchaseFeedback(
                        entry.collection()
                );


        String buyText;

        int buyTextColor;

        int buyBackground;


        if (unavailable) {

            buyText =
                    "Unavailable";

            buyTextColor =
                    0xFFAAAAAA;

            buyBackground =
                    0xFF303030;

        } else {

            buyText =
                    "Buy";

            buyTextColor =
                    0xFFFFFFFF;

            buyBackground =
                    buyHovered
                            ? 0xFF4D704D
                            : 0xFF365536;
        }

        

        if (feedback != null) {

            switch (feedback.result()) {

                case PurchaseResultPayload.SUCCESS -> {

                    buyText =
                            "SUCCESS!";

                    buyBackground =
                            0xFF3E7A43;

                    buyTextColor =
                            0xFFAAFFAA;
                }


                case PurchaseResultPayload.NOT_ENOUGH -> {

                    buyText =
                            "TOO BROKE";

                    buyBackground =
                            0xFF663333;

                    buyTextColor =
                            0xFFFF7777;
                }


                case PurchaseResultPayload.NEED_EXACT -> {

                    buyText =
                            "NEED EXACT";

                    buyBackground =
                            0xFF663333;

                    buyTextColor =
                            0xFFFF7777;
                }


                case PurchaseResultPayload.UNAVAILABLE -> {

                    buyText =
                            "UNAVAILABLE";

                    buyBackground =
                            0xFF663333;

                    buyTextColor =
                            0xFFFF7777;
                }
            }
        }


        guiGraphics.fill(
                actionX,
                buyY,
                actionX + BUTTON_WIDTH,
                buyY + BUTTON_HEIGHT,
                buyBackground
        );


        guiGraphics.drawCenteredString(
                font,
                buyText,
                actionX + BUTTON_WIDTH / 2,
                buyY + 6,
                buyTextColor
        );
    }
    
    private Component getEntryTitle(
            CollectionShopEntry entry
    ) {

        return titleCache.computeIfAbsent(entry, this::createEntryTitle);
    }

    private Component createEntryTitle(CollectionShopEntry entry) {
        if (entry.title() != null
                && !entry.title().isBlank()) {

            return Component.literal(
                    entry.title()
            );
        }


        if (!entry.isCase()) {
            return getShopItem(entry).getHoverName();
        }

        return formatCollectionName(
                entry.collection()
        );
    }
    
    private void renderOwnership(
            GuiGraphics guiGraphics,
            CollectionShopEntry entry,
            int x,
            int y
    ) {
        if (minecraft == null || minecraft.player == null) {
            return;
        }

        List<String> skinIds = collectionSkinIds.computeIfAbsent(entry.collection(), collection ->
                getCachedSkins(collection).stream().map(MCPSkinsCompat.SkinInfo::id).distinct().toList());
        int total = skinIds.size();
        int owned = 0;
        for (String skinId : skinIds) {
            if (SkinAttachment.hasSkin(minecraft.player, skinId)) {
                owned++;
            }
        }

        guiGraphics.drawString(
                font,
                Component.translatable("shop.collectioncases.skins_owned", owned, total),
                x,
                y,
                total > 0 && owned == total ? 0xFFFFD86B : 0xFF777777,
                false
        );
    }

    private void renderDescription(
            GuiGraphics guiGraphics,
            CollectionShopEntry entry,
            int x,
            int y,
            int maxWidth
    ) {

        if (entry.description() == null
                || entry.description().isBlank()) {

            return;
        }


        List<FormattedCharSequence> lines = descriptionCache.computeIfAbsent(
                new DescriptionKey(entry.description(), maxWidth),
                key -> font.split(Component.literal(key.text()), key.width()));

        int maxLines =
                2;


        int lineCount =
                Math.min(
                        maxLines,
                        lines.size()
                );


        for (int i = 0; i < lineCount; i++) {

            guiGraphics.drawString(
                    font,
                    lines.get(i),
                    x,
                    y + i * 10,
                    0xFFB8B8B8,
                    false
            );
        }
    }
    @Override
    public void tick() {

        super.tick();


        if (!closing) {
            return;
        }


        if (Util.getMillis() - animationStartTime
                < CLOSE_ANIMATION_MS) {

            return;
        }


        if (minecraft != null) {

            minecraft.setScreen(
                    null
            );
        }
    }
    @Override
    public void onClose() {

        if (closing) {
            return;
        }

        closing =
                true;

        animationStartTime =
                Util.getMillis();

        playShopCloseSound();
    }
    
    private static Component formatCollectionName(
            String collection
    ) {

        if (collection == null
                || collection.isBlank()) {

            return Component.empty();
        }


        String cleaned =
                collection
                        .replace('_', ' ')
                        .replace('-', ' ');


        String[] words =
                cleaned.split("\\s+");


        StringBuilder result =
                new StringBuilder();


        for (String word : words) {

            if (word.isBlank()) {
                continue;
            }

            if (!result.isEmpty()) {
                result.append(' ');
            }

            result.append(
                    Character.toUpperCase(
                            word.charAt(0)
                    )
            );

            if (word.length() > 1) {

                result.append(
                        word.substring(1)
                                .toLowerCase(
                                        Locale.ROOT
                                )
                );
            }
        }


        return Component.literal(
                result.toString()
        );
    }
    
    @Override
    public boolean mouseScrolled(
            double mouseX,
            double mouseY,
            double scrollX,
            double scrollY
    ) {
    	
    	if (closing
    	        || Util.getMillis() - animationStartTime
    	                < OPEN_ANIMATION_MS) {

    	    return true;
    	}

        int maxScroll =
                getMaxScroll();


        scrollOffset = Mth.clamp((int) Math.round(scrollOffset - scrollY * 24.0D), 0, maxScroll);

        return true;
    }
    
    // Keep tab navigation outside the scrolling list.
    private void renderTabs(GuiGraphics guiGraphics, int mouseX, int mouseY) {
        firstVisibleTab = Mth.clamp(firstVisibleTab, 0, Math.max(0, tabs.size() - visibleTabCount()));
        for (int i = firstVisibleTab; i < Math.min(tabs.size(), firstVisibleTab + visibleTabCount()); i++) {
            boolean selected = selectedTab == i;
            int x = getTabX(i);
            boolean hovered = isInside(mouseX, mouseY, x, TAB_Y, TAB_WIDTH, TAB_HEIGHT);
            trackButtonHover("tab:" + i, hovered);
            guiGraphics.fill(x, TAB_Y, x + TAB_WIDTH, TAB_Y + TAB_HEIGHT,
                    selected ? 0xFF454545 : hovered ? 0xFF383838 : 0xFF242424);
            if (selected) {
                guiGraphics.fill(x, TAB_Y + TAB_HEIGHT - 2, x + TAB_WIDTH,
                        TAB_Y + TAB_HEIGHT, 0xFFFFD86B);
            }
            String title = tabTitle(tabs.get(i)).getString();
            if (font.width(title) > TAB_WIDTH - 10) {
                title = font.plainSubstrByWidth(title, TAB_WIDTH - 10 - font.width("...")) + "...";
            }
            guiGraphics.drawCenteredString(font, title, x + TAB_WIDTH / 2, TAB_Y + 6,
                    selected ? 0xFFFFD86B : 0xFFD0D0D0);
        }
        if (tabs.size() > visibleTabCount()) {
            int left = (width - getListWidth()) / 2;
            guiGraphics.drawString(font, "<", left + 4, TAB_Y + 6,
                    firstVisibleTab > 0 ? 0xFFFFFFFF : 0xFF555555, false);
            guiGraphics.drawString(font, ">", left + getListWidth() - 14, TAB_Y + 6,
                    firstVisibleTab + visibleTabCount() < tabs.size() ? 0xFFFFFFFF : 0xFF555555, false);
        }
    }

    private void sortListings() {
        Comparator<CollectionShopEntry> byName = Comparator.comparing(
                entry -> getEntryTitle(entry).getString(), String.CASE_INSENSITIVE_ORDER);
        Comparator<CollectionShopEntry> comparator = sortByPrice
                ? Comparator.comparingInt(CollectionShopEntry::price).thenComparing(byName) : byName;
        if (sortDescending) {
            comparator = comparator.reversed();
        }
        comparator = comparator.thenComparing(CollectionShopEntry::collection);
        final Comparator<CollectionShopEntry> ordering = comparator;
        entriesByTab.replaceAll((tab, listings) -> listings.stream().sorted(ordering).toList());
        entries = tabs.isEmpty() ? List.of() : entriesByTab.getOrDefault(tabs.get(selectedTab).id(), List.of());
    }

    private void changeSorting(boolean field) {
        if (field) {
            sortByPrice = !sortByPrice;
        } else {
            sortDescending = !sortDescending;
        }
        sortListings();
        scrollOffset = 0;
        smoothScroll.reset(0);
        renderedScroll = 0;
        java.util.Arrays.fill(tabScrollOffsets, 0);
        hoveredBuyEntry = null;
    }

    // Keep sorting available while the listings scroll.
    private void renderSorting(GuiGraphics graphics, int mouseX, int mouseY) {
        int left = (width - getListWidth()) / 2;
        int buttonWidth = Math.min(110, (getListWidth() - 6) / 2);
        for (int i = 0; i < 2; i++) {
            int x = left + i * (buttonWidth + 6);
            boolean hovered = isInside(mouseX, mouseY, x, 56, buttonWidth, 20);
            trackButtonHover("sort:" + i, hovered);
            graphics.fill(x, 56, x + buttonWidth, 76, hovered ? 0xFF454545 : 0xFF303030);
            String key = i == 0 ? (sortByPrice ? "price" : "name")
                    : (sortDescending ? "descending" : "ascending");
            graphics.drawCenteredString(font, Component.translatable("shop.collectioncases.sort." + key),
                    x + buttonWidth / 2, 62, 0xFFD0D0D0);
        }
    }

    private Component tabTitle(ShopTab tab) {
        return switch (tab.id()) {
            case ShopTab.TOOLS -> tab.title().equals("Tools")
                    ? Component.translatable("shop.collectioncases.tools") : Component.literal(tab.title());
            case ShopTab.CASES -> tab.title().equals("Cases")
                    ? Component.translatable("shop.collectioncases.cases") : Component.literal(tab.title());
            case ShopTab.MISC -> tab.title().equals("Misc")
                    ? Component.translatable("shop.collectioncases.misc") : Component.literal(tab.title());
            default -> Component.literal(tab.title());
        };
    }

    private int visibleTabCount() {
        return Math.max(1, (getListWidth() - 40 + TAB_GAP) / (TAB_WIDTH + TAB_GAP));
    }

    private int getTabX(int index) {
        return (width - getListWidth()) / 2 + 20 + (index - firstVisibleTab) * (TAB_WIDTH + TAB_GAP);
    }

    private void selectTab(int tab) {
        if (selectedTab == tab) {
            return;
        }
        tabScrollOffsets[selectedTab] = scrollOffset;
        selectedTab = tab;
        entries = entriesByTab.getOrDefault(tabs.get(tab).id(), List.of());
        scrollOffset = Mth.clamp(tabScrollOffsets[tab], 0, getMaxScroll());
        smoothScroll.reset(scrollOffset);
        renderedScroll = scrollOffset;
        hoveredBuyEntry = null;
        hoveredButtons.clear();
        hoveredButtonsThisFrame.clear();
    }

    private ItemStack getShopItem(CollectionShopEntry entry) {
        return shopItemCache.computeIfAbsent(entry.collection(), ignored ->
                com.notmjonter.collectioncases.shop.ShopItemStacks.create(entry, minecraft.level.registryAccess()));
    }

    // Share row positions between drawing, clicks and scroll limits.
    private int getEntryOffset(int index) {
        return index * (ENTRY_HEIGHT + ENTRY_GAP);
    }

    private int getMaxScroll() {

        int contentHeight = entries.isEmpty() ? 0
                : getEntryOffset(entries.size() - 1) + ENTRY_HEIGHT;


        int visibleHeight =
                height
                        - HEADER_HEIGHT
                        - BOTTOM_MARGIN;


        return Math.max(
                0,
                contentHeight
                        - visibleHeight
        );
    }
    
    @Override
    public boolean mouseClicked(
            double mouseX,
            double mouseY,
            int button
    ) {

        if (button != 0) {

            return super.mouseClicked(
                    mouseX,
                    mouseY,
                    button
            );
        }
        if (closing
                || Util.getMillis() - animationStartTime
                        < OPEN_ANIMATION_MS) {

            return true;
        }
        
        int closeX =
                getCloseButtonX();

        int closeY =
                getCloseButtonY();

        int closeSize =
                getCloseButtonSize();


        if (button == 0
                && isInside(
                        mouseX,
                        mouseY,
                        closeX,
                        closeY,
                        closeSize,
                        closeSize
                )) {

            onClose();

            return true;
        }


        int sortLeft = (width - getListWidth()) / 2;
        int sortWidth = Math.min(110, (getListWidth() - 6) / 2);
        for (int i = 0; i < 2; i++) {
            if (isInside(mouseX, mouseY, sortLeft + i * (sortWidth + 6), 56, sortWidth, 20)) {
                changeSorting(i == 0);
                return true;
            }
        }

        int tabLeft = (width - getListWidth()) / 2;
        if (tabs.size() > visibleTabCount() && mouseY >= TAB_Y && mouseY < TAB_Y + TAB_HEIGHT) {
            if (mouseX >= tabLeft && mouseX < tabLeft + 20) {
                firstVisibleTab = Math.max(0, firstVisibleTab - visibleTabCount());
                return true;
            }
            if (mouseX >= tabLeft + getListWidth() - 20 && mouseX < tabLeft + getListWidth()) {
                firstVisibleTab = Math.min(Math.max(0, tabs.size() - visibleTabCount()), firstVisibleTab + visibleTabCount());
                return true;
            }
        }
        for (int i = firstVisibleTab; i < Math.min(tabs.size(), firstVisibleTab + visibleTabCount()); i++) {
            if (isInside(mouseX, mouseY, getTabX(i), TAB_Y, TAB_WIDTH, TAB_HEIGHT)) {
                selectTab(i);
                return true;
            }
        }

        int listWidth =
                getListWidth();

        int listX =
                (width - listWidth)
                        / 2;


        for (int i = 0; i < entries.size(); i++) {

            CollectionShopEntry entry =
                    entries.get(i);


            int entryY = HEADER_HEIGHT + getEntryOffset(i) - renderedScroll;


            // Ignore clicks on rows outside the visible list.
            if (mouseY < HEADER_HEIGHT || mouseY >= height - BOTTOM_MARGIN
                    || entryY + ENTRY_HEIGHT < HEADER_HEIGHT
                    || entryY > height - BOTTOM_MARGIN) {

                continue;
            }


            int actionX =
                    listX
                            + listWidth
                            - BUTTON_WIDTH
                            - CONTENT_PADDING;


            int previewY =
                    entryY + 26;

            int buyY =
                    entryY + 50;


            if (entry.isCase() && isInside(
                    mouseX,
                    mouseY,
                    actionX,
                    previewY,
                    BUTTON_WIDTH,
                    BUTTON_HEIGHT
            )) {

                Minecraft.getInstance()
                        .setScreen(
                                new CollectionCasePreviewScreen(
                                        this,
                                        entry
                                )
                        );

                return true;
            }




            if (isInside(
                    mouseX,
                    mouseY,
                    actionX,
                    buyY,
                    BUTTON_WIDTH,
                    BUTTON_HEIGHT
            )) {

                if (entry.price() <= 0) {

                    return true;
                }


                onBuyPressed(
                        entry
                );

                return true;
            }
        }


        return super.mouseClicked(
                mouseX,
                mouseY,
                button
        );
    }
    
    @Override
    public boolean isPauseScreen() {
        return false;
    }
    
    private static boolean isInside(
            double mouseX,
            double mouseY,
            int x,
            int y,
            int width,
            int height
    ) {

        return mouseX >= x
                && mouseX < x + width
                && mouseY >= y
                && mouseY < y + height;
    }
    

    
    private void renderNormalCollectionIcon(
            GuiGraphics guiGraphics,
            CollectionShopEntry entry,
            int x,
            int y,
            int size
    ) {

        // Use the custom icon when one is available.
        if (entry.shopIcon() != null
                && !entry.shopIcon().isBlank()) {

            ResourceLocation icon =
                    ResourceLocation.tryParse(
                            entry.shopIcon()
                    );

            if (icon != null
                    && Minecraft.getInstance()
                            .getResourceManager()
                            .getResource(icon)
                            .isPresent()) {

                guiGraphics.blit(
                        icon,
                        x,
                        y,
                        size,
                        size,
                        0.0F,
                        0.0F,
                        64,
                        64,
                        64,
                        64
                );

                return;
            }
        }


        // Use the item model when no custom icon is available.
        ItemStack caseStack =
                entry.isCase() ? caseIconCache.computeIfAbsent(entry.collection(), ignored -> createCaseStack(entry)) : getShopItem(entry);

        float scale =
                (size / 16.0F)
                        * 0.95F;

        guiGraphics.pose().pushPose();

        guiGraphics.pose().translate(
                x + size / 2.0F,
                y + size / 2.0F,
                0.0F
        );

        guiGraphics.pose().scale(
                scale,
                scale,
                1.0F
        );

        guiGraphics.renderItem(
                caseStack,
                -8,
                -8
        );

        guiGraphics.pose().popPose();
    }
    
    private void renderFlipbookSkinIcon(
            GuiGraphics guiGraphics,
            CollectionShopEntry entry,
            int x,
            int y,
            int size,
            long hoverStart,
            long now
    ) {

    	List<MCPSkinsCompat.SkinInfo> skins =
    	        getCachedSkins(
    	                entry.collection()
    	        );


        if (skins.isEmpty()) {

            renderNormalCollectionIcon(
                    guiGraphics,
                    entry,
                    x,
                    y,
                    size
            );

            return;
        }


        int frame =
                (int) (
                        (now - hoverStart)
                                / SKIN_FRAME_MS
                );

        frame =
                Math.floorMod(
                        frame,
                        skins.size()
                );


        MCPSkinsCompat.SkinInfo skin =
                skins.get(frame);


        if (minecraft == null
                || minecraft.level == null) {

            renderNormalCollectionIcon(
                    guiGraphics,
                    entry,
                    x,
                    y,
                    size
            );

            return;
        }


        ItemStack skinStack =
                getCachedSkinStack(
                        skin
                );


        if (skinStack.isEmpty()) {

            renderNormalCollectionIcon(
                    guiGraphics,
                    entry,
                    x,
                    y,
                    size
            );

            return;
        }


        float scale =
                size / 16.0F;


        guiGraphics.pose().pushPose();

        guiGraphics.pose().translate(
                x + size / 2.0F,
                y + size / 2.0F,
                0.0F
        );

        guiGraphics.pose().scale(
                scale,
                scale,
                1.0F
        );

        guiGraphics.renderItem(
                skinStack,
                -8,
                -8
        );

        guiGraphics.pose().popPose();
    }
    
    
    private List<MCPSkinsCompat.SkinInfo> getCachedSkins(
            String collection
    ) {

        return collectionSkinCache.computeIfAbsent(
                collection,
                key ->
                        MCPSkinsCompat
                                .getSkinsInCollection(key)
                                .stream()
                                .sorted(
                                        Comparator
                                                .comparingInt(
                                                        (MCPSkinsCompat.SkinInfo skin) ->
                                                                getRarityOrder(
                                                                        skin.rarityId()
                                                                )
                                                )
                                                .thenComparing(
                                                        MCPSkinsCompat.SkinInfo::name,
                                                        String.CASE_INSENSITIVE_ORDER
                                                )
                                )
                                .toList()
        );
    }
    
    private void onBuyPressed(
            CollectionShopEntry entry
    ) {

        if (entry.price() <= 0) {
            return;
        }


        PacketDistributor.sendToServer(
                new PurchaseCasePayload(
                        entry.collection(), !entry.isCase()
                )
        );
    }
    
    public void showPurchaseResult(
            String collection,
            byte result
    ) {

        purchaseFeedback.put(
                collection,
                new PurchaseFeedback(
                        result,
                        Util.getMillis()
                                + PURCHASE_FEEDBACK_MS
                )
        );
        
        if (result == PurchaseResultPayload.SUCCESS) {

            playSuccessSound();

        } else {

            playDenySound();
        }
    }
    
    private PurchaseFeedback getPurchaseFeedback(
            String collection
    ) {

        PurchaseFeedback feedback =
                purchaseFeedback.get(
                        collection
                );


        if (feedback == null) {
            return null;
        }


        if (Util.getMillis()
                >= feedback.expiresAt()) {

            purchaseFeedback.remove(
                    collection
            );

            return null;
        }


        return feedback;
    }
    
    private ItemStack getCachedSkinStack(
            MCPSkinsCompat.SkinInfo skin
    ) {

        if (minecraft == null
                || minecraft.level == null) {

            return ItemStack.EMPTY;
        }


        return ClientSkinPreviewHelper.request(minecraft.level, skin.id());
    }
    
    private void playShopOpenSound() {

        if (minecraft == null) {
            return;
        }

        minecraft.getSoundManager()
                .play(
                        SimpleSoundInstance.forUI(
                                ModSounds.SHOP_OPEN.get(),
                                1.0F
                        )
                );
    }


    private void playShopCloseSound() {

        if (minecraft == null) {
            return;
        }

        minecraft.getSoundManager()
                .play(
                        SimpleSoundInstance.forUI(
                                ModSounds.SHOP_CLOSE.get(),
                                1.0F
                        )
                );
    }
    
    private void playHoverSound() {

        if (minecraft == null) {
            return;
        }

        minecraft.getSoundManager()
                .play(
                        SimpleSoundInstance.forUI(
                                ModSounds.BUTTON_HOVER.get(),
                                1.0F,
                                0.65F
                        )
                );
    }


    private void playDenySound() {

        if (minecraft == null) {
            return;
        }

        minecraft.getSoundManager()
                .play(
                        SimpleSoundInstance.forUI(
                                ModSounds.BUTTON_CLICK_DENY.get(),
                                1.0F,
                                1.0F
                        )
                );
    }
    
    private void playSuccessSound() {

        if (minecraft == null) {
            return;
        }

        minecraft.getSoundManager()
                .play(
                        SimpleSoundInstance.forUI(
                                ModSounds.BUTTON_CLICK_SUCCESS.get(),
                                1.0F,
                                1.0F
                        )
                );
    }
    
    private void trackButtonHover(
            String key,
            boolean hovered
    ) {

        if (!hovered) {
            return;
        }


        hoveredButtonsThisFrame.add(
                key
        );


        if (!hoveredButtons.contains(
                key
        )) {

            playHoverSound();
        }
    }
    private float getAnimationProgress() {

        long duration =
                closing
                        ? CLOSE_ANIMATION_MS
                        : OPEN_ANIMATION_MS;

        float progress =
                (Util.getMillis() - animationStartTime)
                        / (float) duration;

        return Mth.clamp(
                progress,
                0.0F,
                1.0F
        );
    }


    private float getAnimatedScale() {

        float progress =
                getAnimationProgress();

        if (closing) {

            // Shrink smoothly when closing.
            float eased =
                    progress * progress * progress;

            return Mth.lerp(
                    eased,
                    1.0F,
                    CLOSED_SCALE
            );
        }


        // Overshoot slightly when opening.
        float c1 =
                1.70158F;

        float c3 =
                c1 + 1.0F;

        float value =
                progress - 1.0F;

        float eased =
                1.0F
                        + c3 * value * value * value
                        + c1 * value * value;

        return Mth.lerp(
                eased,
                CLOSED_SCALE,
                1.0F
        );
    }


    private float getAnimatedYOffset() {

        float progress =
                getAnimationProgress();

        if (closing) {

            float eased =
                    progress * progress;

            return Mth.lerp(
                    eased,
                    0.0F,
                    6.0F
            );
        }


        float inverse =
                1.0F - progress;

        return inverse
                * inverse
                * 6.0F;
    }
    private float getGuiScaleX() {

        return width / REFERENCE_WIDTH;
    }


    private float getGuiScaleY() {

        return height / REFERENCE_HEIGHT;
    }


    private int getCloseButtonSize() {

        return Math.round(
                CLOSE_BUTTON_SIZE
                        * getGuiScaleX()
        );
    }


    private int getCloseButtonX() {

        int size =
                getCloseButtonSize();

        int right =
                Math.round(
                        CLOSE_BUTTON_RIGHT
                                * getGuiScaleX()
                );

        return width
                - right
                - size;
    }


    private int getCloseButtonY() {

        return Math.round(
                CLOSE_BUTTON_TOP
                        * getGuiScaleY()
        );
    }
    private void renderCloseButton(
            GuiGraphics guiGraphics,
            int mouseX,
            int mouseY
    ) {

        int x =
                getCloseButtonX();

        int y =
                getCloseButtonY();



        boolean hovered =
                isInside(
                        mouseX,
                        mouseY,
                        x,
                        y,
                        getCloseButtonSize(),
                        getCloseButtonSize()
                );


        // Highlight the close button; its X is part of the background texture.
        if (hovered) {

            guiGraphics.fill(
                    x,
                    y,
                    x + getCloseButtonSize(),
                    y + getCloseButtonSize(),
                    0x55FFFFFF
            );
        }
    }
}
