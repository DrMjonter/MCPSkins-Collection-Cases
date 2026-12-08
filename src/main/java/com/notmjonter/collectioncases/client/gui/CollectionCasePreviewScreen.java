package com.notmjonter.collectioncases.client.gui;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import net.minecraft.Util;
import net.minecraft.ChatFormatting;

import com.notmjonter.collectioncases.network.PurchaseResultPayload;

import org.minechestplate.mcpskins.client.gui.Item3DPodiumWidget;
import org.minechestplate.mcpskins.skin.SkinAttachment;
import com.notmjonter.collectioncases.registry.ModSounds;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;

import com.notmjonter.collectioncases.client.ClientSkinPreviewHelper;
import com.notmjonter.collectioncases.compat.MCPSkinsCompat;
import com.notmjonter.collectioncases.compat.MCPSkinsCompat.SkinInfo;
import com.notmjonter.collectioncases.registry.ModDataComponents;
import com.notmjonter.collectioncases.shop.CollectionShopEntry;
import com.notmjonter.collectioncases.network.PurchaseCasePayload;

import net.neoforged.neoforge.network.PacketDistributor;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

public class CollectionCasePreviewScreen extends Screen implements PurchaseResultReceiver {

    // Zoom multipliers
    private static final Map<String, Float> GUN_PREVIEW_ZOOM = Map.of(
            "tacz:b93r", 2.0F,
            "tacz:db_short", 1.4F,
            "tacz:deagle", 2.0F,
            "tacz:glock_17", 2.0F,
            "tacz:m1911", 2.0F,
            "tacz:p320", 2.0F
    );
    private static final float PODIUM_ZOOM_STEP = 0.12F;
    private static final float BASE_PREVIEW_ZOOM = 1.0F - 4.0F * PODIUM_ZOOM_STEP;

    private final String collection;
    
    private boolean buyHovered = false;
    
    private long openTime;
    private boolean closing = false;
    private long closeTime = 0L;
    private static final float CLOSE_ANIMATION_MS = 100.0F;
    private static final float OPEN_ANIMATION_MS = 180.0F;
    
    private final CollectionShopEntry shopEntry;
    
    private final PurchaseCostPopup costPopup = new PurchaseCostPopup();

    private List<SkinInfo> skins = List.of();
    private final Map<String, String> rarityChanceLabels = new java.util.HashMap<>();

    public void setRarityChances(String collectionId, Map<String, Double> chances) {
        if (!collection.equals(collectionId)) return;
        rarityChanceLabels.clear();
        chances.forEach((rarity, chance) -> rarityChanceLabels.put(formatRarityName(rarity),
                chance > 0.0D && chance < 0.0001D ? "<0.01%"
                        : String.format(java.util.Locale.ROOT, "%.2f%%", chance * 100.0D)));
    }

    private List<ListEntry> listEntries = List.of();

    private int selectedIndex = 0;
    
    private int scrollOffset = 0;
    private final SmoothScroll smoothScroll = new SmoothScroll();
    private int renderedScroll;
    
    private static final int BUY_BUTTON_WIDTH = 90;

    private static final int BUY_BUTTON_HEIGHT = 22;

    private int getBuyButtonX() {
        return width / 4 - BUY_BUTTON_WIDTH / 2;
    }


    private int getBuyButtonY() {

        return height
                - BUY_BUTTON_HEIGHT
                - 10;
    }
    
    private static final long PURCHASE_FEEDBACK_MS =
            1000L;

    private byte purchaseResult =
            -1;

    private long purchaseFeedbackUntil =
            0L;

    private boolean buyHoveredLastFrame =
            false;

    private static final int ENTRY_HEIGHT = 24;
    private static final int ENTRY_GAP = 3;

    private final Item3DPodiumWidget podium =
            new Item3DPodiumWidget();
    private final Screen parentScreen;
    
    public CollectionCasePreviewScreen(
            Screen parentScreen,
            CollectionShopEntry shopEntry
    ) {

        super(
                Component.literal(
                        "Collection Preview"
                )
        );

        this.parentScreen =
                parentScreen;

        this.shopEntry =
                shopEntry;

        this.collection =
                shopEntry == null
                        ? ""
                        : shopEntry.collection();
    }
    
    private static int getRarityColor(
            String rarityId
    ) {

        if (rarityId == null) {
            return 0xFFFFFF;
        }

        return switch (
                rarityId.toLowerCase(
                        java.util.Locale.ROOT
                )
        ) {
            case "uncommon" ->
                    0x55FF55;

            case "rare" ->
                    0x55FFFF;

            case "epic" ->
                    0xFF55FF;

            case "legendary" ->
                    0xFFAA00;

            case "common" ->
                    0xFFFFFF;

            default ->
                    0xFFFFFF;
        };
    }
    
    @Override
    public boolean isPauseScreen() {
        return false;
    }
    
    private record ListEntry(
            String header,
            int skinIndex
    ) {

        static ListEntry header(
                String text
        ) {
            return new ListEntry(
                    text,
                    -1
            );
        }


        static ListEntry skin(
                int index
        ) {
            return new ListEntry(
                    null,
                    index
            );
        }


        boolean isHeader() {
            return skinIndex < 0;
        }
    }


    public CollectionCasePreviewScreen(
    		Screen parentScreen,
            String collection
    ) {

        super(
                Component.literal(
                        "Preview Collection"
                )
        );
        
        this.parentScreen = parentScreen;
        this.shopEntry = null;
        this.collection =
                collection == null
                        ? ""
                        : collection;
    }
    
    public CollectionCasePreviewScreen(
            String collection
    ) {

        this(
                null,
                collection
        );
    }
    
    
    public CollectionCasePreviewScreen(
            ItemStack caseStack
    ) {

        this(
                caseStack.get(
                        ModDataComponents.COLLECTION.get()
                )
        );
    }

    
    private void renderSkinList(
            GuiGraphics guiGraphics,
            int mouseX,
            int mouseY
    ) {

        int listX =
                width / 2 + 10;

        int listY =
                35;

        int listWidth =
                width / 2 - 30;

        int listHeight =
                height - 55;

        guiGraphics.fill(
                listX,
                listY,
                listX + listWidth,
                listY + listHeight,
                0xAA101010
        );

        int rowHeight =
                ENTRY_HEIGHT + ENTRY_GAP;

        int firstIndex = renderedScroll / rowHeight;
        int endIndex = Math.min(listEntries.size(), (renderedScroll + listHeight) / rowHeight + 1);
        guiGraphics.enableScissor(listX, listY, listX + listWidth, listY + listHeight);
        for (int i = firstIndex; i < endIndex; i++) {
            ListEntry entry = listEntries.get(i);
            int entryY = listY + i * rowHeight - renderedScroll;

        	if (entry.isHeader()) {

        	    String rarityId =
        	            entry.header()
        	                    .toLowerCase(
        	                            java.util.Locale.ROOT
        	                    );

        	    int rarityColor =
        	            getRarityColor(
        	                    rarityId
        	            );

        	    guiGraphics.drawString(
        	            font,
        	            entry.header(),
        	            listX + 5,
        	            entryY + 8,
        	            rarityColor,
        	            false
        	    );

            String chance = rarityChanceLabels.get(entry.header());
            if (chance != null) {
                guiGraphics.pose().pushPose();
                guiGraphics.pose().translate(listX + 5 + font.width(entry.header()) + 7, entryY + 9, 0);
                guiGraphics.pose().scale(0.8F, 0.8F, 1.0F);
                guiGraphics.drawString(font, chance, 0, 0, 0xFFAAAAAA, false);
                guiGraphics.pose().popPose();
            }

        	    guiGraphics.fill(
        	            listX + 2,
        	            entryY + ENTRY_HEIGHT - 2,
        	            listX + listWidth - 2,
        	            entryY + ENTRY_HEIGHT - 1,
        	            0xFF000000 | rarityColor
        	    );

        	    continue;
        	}

        	int skinIndex =
        	        entry.skinIndex();

        	SkinInfo skin =
        	        skins.get(
        	                skinIndex
        	        );

        	boolean selected =
        	        skinIndex == selectedIndex;
            boolean hovered =
                    mouseX >= listX
                            && mouseX < listX + listWidth
                            && mouseY >= entryY
                            && mouseY < entryY + ENTRY_HEIGHT;

            int backgroundColor;

            if (selected) {
                backgroundColor =
                        0xCC454545;
            } else if (hovered) {
                backgroundColor =
                        0xCC303030;
            } else {
                backgroundColor =
                        0xAA202020;
            }

            guiGraphics.fill(
                    listX + 2,
                    entryY,
                    listX + listWidth - 2,
                    entryY + ENTRY_HEIGHT,
                    backgroundColor
            );

            int rarityColor =
                    getRarityColor(
                    		formatRarityName(
                    		        skin.rarityId()
                    		)
                    );

            guiGraphics.fill(
                    listX + 2,
                    entryY,
                    listX + 5,
                    entryY + ENTRY_HEIGHT,
                    0xFF000000 | rarityColor
            );

            boolean owned = minecraft != null && minecraft.player != null
                    && SkinAttachment.hasSkin(minecraft.player, skin.id());
            String displayName = font.plainSubstrByWidth(skin.name(),
                    Math.max(0, listWidth - (owned ? 32 : 18)));

            // Leave room beside the name for the ownership checkmark.
            guiGraphics.drawString(
                    font,
                    displayName,
                    listX + 10,
                    entryY + 5,
                    0xFFFFFF,
                    false
            );

            if (owned) {
                int checkX = listX + 15 + font.width(displayName);
                int checkY = entryY + 6;
                // Draw a small pixel checkmark so it works with any font.
                for (int pixel = 0; pixel < 3; pixel++) {
                    guiGraphics.fill(checkX + pixel, checkY + 2 + pixel,
                            checkX + pixel + 1, checkY + 4 + pixel, 0xFF8FBE83);
                }
                for (int pixel = 0; pixel < 5; pixel++) {
                    guiGraphics.fill(checkX + 3 + pixel, checkY + 3 - pixel,
                            checkX + 4 + pixel, checkY + 5 - pixel, 0xFF8FBE83);
                }
            }

            // Show rarity below the name.
            guiGraphics.drawString(
                    font,
                    formatRarityName(
                            skin.rarityId()
                    ),
                    listX + 10,
                    entryY + 14,
                    rarityColor,
                    false
            );
        }
        guiGraphics.disableScissor();
    }

    @Override
    protected void init() {
        PacketDistributor.sendToServer(new com.notmjonter.collectioncases.network.RequestCaseOddsPayload(collection));

    	skins =
    	        MCPSkinsCompat
    	                .getSkinsInCollection(
    	                        collection
    	                )
    	                .stream()
    	                .sorted(
    	                        Comparator
    	                                .comparingInt(
    	                                        (SkinInfo skin) ->
    	                                                getRarityOrder(
    	                                                        skin.rarityId()
    	                                                )
    	                                )
    	                                .thenComparing(
    	                                        SkinInfo::name,
    	                                        String.CASE_INSENSITIVE_ORDER
    	                                )
    	                )
    	                .toList();
    	java.util.ArrayList<ListEntry> entries =
    	        new java.util.ArrayList<>();

    	String previousRarity =
    	        null;

    	for (int i = 0; i < skins.size(); i++) {

    	    SkinInfo skin =
    	            skins.get(i);

    	    String rarity =
    	            skin.rarityId() == null
    	                    ? "unknown"
    	                    : skin.rarityId()
    	                            .toLowerCase(
    	                                    java.util.Locale.ROOT
    	                            );

    	    if (!rarity.equals(
    	            previousRarity
    	    )) {

    	        entries.add(
    	                ListEntry.header(
    	                		formatRarityName(
    	                                rarity
    	                        )
    	                )
    	        );

    	        previousRarity =
    	                rarity;
    	    }

    	    entries.add(
    	            ListEntry.skin(i)
    	    );
    	}

    	listEntries =
    	        List.copyOf(entries);

        podium.resetView();

        // Hide the podium frame because this screen supplies its own layout.
        podium.setChrome(false);

        int viewerX = 20;
        int viewerY = 35;

        int viewerWidth =
                Math.max(
                        100,
                        width / 2 - 30
                );

        int viewerHeight =
                Math.max(
                        100,
                        height - 60
                );

        podium.setBounds(
                viewerX,
                viewerY,
                viewerWidth,
                viewerHeight
        );

        if (!skins.isEmpty()) {
            selectSkin(0);
        }
        openTime = net.minecraft.Util.getMillis();
    }
    
    private static int getRarityOrder(
            String rarityId
    ) {

        if (rarityId == null) {
            return 999;
        }

        return switch (
                rarityId.toLowerCase(
                        java.util.Locale.ROOT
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


    private void selectSkin(
            int index
    ) {

        if (index < 0
                || index >= skins.size()) {

            return;
        }

        selectedIndex = index;

        SkinInfo skin =
                skins.get(
                        selectedIndex
                );

        if (minecraft == null
                || minecraft.level == null) {

            return;
        }

        ItemStack previewStack =
                ClientSkinPreviewHelper
                        .request(
                                minecraft.level,
                                skin.id()
                        );

        podium.setStack(
                previewStack
        );

        podium.resetView();

        String gunId = MCPSkinsCompat.getBaseGunForSkin(skin.id()).orElse("");
        float zoomMultiplier = GUN_PREVIEW_ZOOM.getOrDefault(gunId, 1.0F);
        float targetZoom = BASE_PREVIEW_ZOOM * zoomMultiplier;
        podium.onMouseScrolled((targetZoom - 1.0F) / PODIUM_ZOOM_STEP);
    }

    @Override
    public void renderBackground(
            GuiGraphics guiGraphics,
            int mouseX,
            int mouseY,
            float partialTick
    ) {
    }

    @Override
    public void render(
            GuiGraphics guiGraphics,
            int mouseX,
            int mouseY,
            float partialTick
    ) {
    	
        if (minecraft.level != null && !skins.isEmpty()) {
            ItemStack ready = ClientSkinPreviewHelper.request(minecraft.level, skins.get(selectedIndex).id());
            if (podium.getStack() != ready) podium.setStack(ready);
            if (net.minecraft.Util.getMillis() - openTime >= 180L && !closing) {
                for (int i = selectedIndex + 1; i < Math.min(skins.size(), selectedIndex + 4); i++) {
                    ClientSkinPreviewHelper.prefetch(minecraft.level, skins.get(i).id());
                }
                ClientSkinPreviewHelper.prepareNext(minecraft.level);
            }
        }
        int maxScroll = Math.max(0, listEntries.size() * (ENTRY_HEIGHT + ENTRY_GAP) - Math.max(0, height - 55));
        scrollOffset = net.minecraft.util.Mth.clamp(scrollOffset, 0, maxScroll);
        renderedScroll = smoothScroll.update(scrollOffset, maxScroll);
        boolean unavailable =
                shopEntry != null
                        && shopEntry.price() <= 0;
    	
    	buyHovered =
    	        false;

        // Keep the background still during the screen animation.
        guiGraphics.fillGradient(
                0,
                0,
                width,
                height,
                0xE0101010,
                0xE0181818
        );


        long currentTime =
                net.minecraft.Util.getMillis();

        float scale;
        float yOffset;


        if (closing) {

            float progress =
                    net.minecraft.util.Mth.clamp(
                            (currentTime - closeTime)
                                    / CLOSE_ANIMATION_MS,
                            0.0F,
                            1.0F
                    );

            // Start closing slowly, then speed up.
            float eased =
                    progress
                            * progress
                            * progress;

            scale =
                    net.minecraft.util.Mth.lerp(
                            eased,
                            1.0F,
                            0.88F
                    );

            yOffset =
                    net.minecraft.util.Mth.lerp(
                            eased,
                            0.0F,
                            12.0F
                    );


            // Return to the parent screen when closing finishes.
            if (progress >= 1.0F) {

                if (minecraft != null) {
                    minecraft.setScreen(
                            parentScreen
                    );
                }

                return;
            }

        } else {

            float progress =
                    net.minecraft.util.Mth.clamp(
                            (currentTime - openTime)
                                    / OPEN_ANIMATION_MS,
                            0.0F,
                            1.0F
                    );

            float eased =
                    1.0F
                            - (float) Math.pow(
                                    1.0F - progress,
                                    3.0D
                            );

            scale =
                    net.minecraft.util.Mth.lerp(
                            eased,
                            0.88F,
                            1.0F
                    );

            yOffset =
                    net.minecraft.util.Mth.lerp(
                            eased,
                            12.0F,
                            0.0F
                    );
        }


        // Scale the screen around its center.
        guiGraphics.pose().pushPose();

        guiGraphics.pose().translate(
                width / 2.0F,
                height / 2.0F + yOffset,
                0.0F
        );

        guiGraphics.pose().scale(
                scale,
                scale,
                1.0F
        );

        guiGraphics.pose().translate(
                -width / 2.0F,
                -height / 2.0F,
                0.0F
        );


        guiGraphics.drawCenteredString(
                font,
                formatCollectionName(collection),
                width / 2,
                12,
                0xFFFFFF
        );

        podium.render(
                guiGraphics,
                partialTick,
                0xFFFFFFFF
        );

        int hintY = getBuyButtonY() - 28;
        guiGraphics.drawCenteredString(
                font,
                Component.translatable("preview.collectioncases.drag_hint",
                        Component.translatable("preview.collectioncases.rotate")
                                .withStyle(ChatFormatting.BOLD, ChatFormatting.ITALIC)),
                width / 4,
                hintY,
                0xFFB8B8B8
        );
        guiGraphics.drawCenteredString(
                font,
                Component.translatable("preview.collectioncases.scroll_hint",
                        Component.translatable("preview.collectioncases.zoom")
                                .withStyle(ChatFormatting.BOLD, ChatFormatting.ITALIC)),
                width / 4,
                hintY + 12,
                0xFFB8B8B8
        );

        renderSkinList(
                guiGraphics,
                mouseX,
                mouseY
        );


        guiGraphics.pose().popPose();
        
        if (shopEntry != null) {

            renderBuyButton(
                    guiGraphics,
                    mouseX,
                    mouseY
            );
        }


        super.render(
                guiGraphics,
                mouseX,
                mouseY,
                partialTick
        );
        
        if (shopEntry != null
                && !unavailable
                && buyHovered) {

            guiGraphics.pose().pushPose();

            // Draw the purchase popup above the rest of the screen.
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
                    shopEntry.price(),
                    mouseX,
                    mouseY
            );


            guiGraphics.pose().popPose();
        }
    }
    
    private void renderBuyButton(
            GuiGraphics guiGraphics,
            int mouseX,
            int mouseY
    ) {

        int buyX =
                getBuyButtonX();

        int buyY =
                getBuyButtonY();
        
        boolean unavailable =
                shopEntry != null
                        && shopEntry.price() <= 0;


        boolean hovered =
                isInside(
                        mouseX,
                        mouseY,
                        buyX,
                        buyY,
                        BUY_BUTTON_WIDTH,
                        BUY_BUTTON_HEIGHT
                );
        buyHovered =
                hovered;


        // Play the sound when the cursor first enters the button.
        if (hovered
                && !buyHoveredLastFrame) {

            playHoverSound();
        }

        buyHoveredLastFrame =
                hovered;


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

        if (Util.getMillis()
                < purchaseFeedbackUntil) {

            switch (purchaseResult) {

                case PurchaseResultPayload.SUCCESS -> {

                    buyText =
                            "PURCHASED!";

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
                            "Unavailable";

                    buyBackground =
                            0xFF663333;

                    buyTextColor =
                            0xFFFF7777;
                }
            }
        }


        guiGraphics.fill(
                buyX,
                buyY,
                buyX + BUY_BUTTON_WIDTH,
                buyY + BUY_BUTTON_HEIGHT,
                buyBackground
        );


        guiGraphics.drawCenteredString(
                font,
                buyText,
                buyX + BUY_BUTTON_WIDTH / 2,
                buyY + 7,
                buyTextColor
        );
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
    
    @Override
    public void showPurchaseResult(
            String collection,
            byte result
    ) {

        // Ignore purchase responses for another collection.
        if (!this.collection.equalsIgnoreCase(
                collection
        )) {

            return;
        }


        purchaseResult =
                result;

        purchaseFeedbackUntil =
                Util.getMillis()
                        + PURCHASE_FEEDBACK_MS;


        if (result
                == PurchaseResultPayload.SUCCESS) {

            playSuccessSound();

        } else {

            playDenySound();
        }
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


	@Override
    public boolean mouseClicked(
            double mouseX,
            double mouseY,
            int button
    ) {
    	
    	if (closing) {
    	    return true;
    	}
    	
    	if (button == 0
    	        && shopEntry != null) {

    	    int buyX =
    	            getBuyButtonX();

    	    int buyY =
    	            getBuyButtonY();


    	    if (isInside(
    	            mouseX,
    	            mouseY,
    	            buyX,
    	            buyY,
    	            BUY_BUTTON_WIDTH,
    	            BUY_BUTTON_HEIGHT
    	    )) {

    	        PacketDistributor.sendToServer(
    	                new PurchaseCasePayload(
    	                        shopEntry.collection()
    	                )
    	        );

    	        return true;
    	    }
    	}

        if (button == 0) {

            int listX =
                    width / 2 + 10;

            int listY =
                    35;

            int listWidth =
                    width / 2 - 30;

            int listHeight =
                    height - 55;

            if (mouseX >= listX
                    && mouseX < listX + listWidth
                    && mouseY >= listY
                    && mouseY < listY + listHeight) {

                int rowHeight =
                        ENTRY_HEIGHT + ENTRY_GAP;

                int entryIndex = (int) ((mouseY - listY + renderedScroll) / rowHeight);

                if (entryIndex >= 0
                        && entryIndex < listEntries.size()) {

                    ListEntry entry =
                            listEntries.get(
                                    entryIndex
                            );

                    // Skip clicks on rarity headers.
                    if (!entry.isHeader()) {

                        selectSkin(
                                entry.skinIndex()
                        );

                        return true;
                    }
                }
            }
        }

        // Handle dragging in the gun preview.
        if (button == 0
                && podium.isInBounds(
                        mouseX,
                        mouseY
                )) {

            podium.onMouseClicked();

            return true;
        }

        return super.mouseClicked(
                mouseX,
                mouseY,
                button
        );
    }


    @Override
    public boolean mouseDragged(
            double mouseX,
            double mouseY,
            int button,
            double dragX,
            double dragY
    ) {

        if (button == 0
                && podium.isInBounds(
                        mouseX,
                        mouseY
                )) {

            podium.onMouseDragged(
                    dragX,
                    dragY
            );

            return true;
        }

        return super.mouseDragged(
                mouseX,
                mouseY,
                button,
                dragX,
                dragY
        );
    }


    @Override
    public boolean mouseReleased(
            double mouseX,
            double mouseY,
            int button
    ) {

        if (button == 0) {
            podium.onMouseReleased();
        }

        return super.mouseReleased(
                mouseX,
                mouseY,
                button
        );
    }
    
    private static String formatRarityName(
            String rarityId
    ) {

        if (rarityId == null
                || rarityId.isBlank()) {

            return "";
        }

        return Character.toUpperCase(
                rarityId.charAt(0)
        )
                + rarityId.substring(1)
                        .toLowerCase(
                                java.util.Locale.ROOT
                        );
    }
    private static String formatCollectionName(
            String collection
    ) {

        if (collection == null
                || collection.isBlank()) {

            return "";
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
                                        java.util.Locale.ROOT
                                )
                );
            }
        }

        return result.toString();
    }


    @Override
    public boolean mouseScrolled(
            double mouseX,
            double mouseY,
            double scrollX,
            double scrollY
    ) {

        int listX =
                width / 2 + 10;

        int listY =
                35;

        int listWidth =
                width / 2 - 30;

        int listHeight =
                height - 55;

        if (mouseX >= listX
                && mouseX < listX + listWidth
                && mouseY >= listY
                && mouseY < listY + listHeight) {

            int rowHeight =
                    ENTRY_HEIGHT + ENTRY_GAP;

            int maxScroll = Math.max(0, listEntries.size() * rowHeight - listHeight);
            scrollOffset = net.minecraft.util.Mth.clamp(
                    (int) Math.round(scrollOffset - scrollY * rowHeight), 0, maxScroll);

            return true;
        }

        // Zoom when scrolling over the gun preview.
        if (podium.isInBounds(
                mouseX,
                mouseY
        )) {

            podium.onMouseScrolled(
                    scrollY
            );

            return true;
        }

        return super.mouseScrolled(
                mouseX,
                mouseY,
                scrollX,
                scrollY
        );
    }
    @Override
    public void onClose() {

        if (closing) {
            return;
        }

        closing = true;
        closeTime = net.minecraft.Util.getMillis();
    }
}
