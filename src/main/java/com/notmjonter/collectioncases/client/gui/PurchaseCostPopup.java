package com.notmjonter.collectioncases.client.gui;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.notmjonter.collectioncases.shop.CurrencyManager;
import com.notmjonter.collectioncases.shop.CurrencyManager.CurrencyAmount;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.item.ItemStack;

public final class PurchaseCostPopup {

    private final Map<Integer, List<CurrencyAmount>>
            breakdownCache =
            new HashMap<>();


    public void render(
            GuiGraphics guiGraphics,
            Font font,
            int screenWidth,
            int screenHeight,
            int price,
            int mouseX,
            int mouseY
    ) {

        List<CurrencyAmount> breakdown =
                breakdownCache.computeIfAbsent(
                        price,
                        CurrencyManager::getPriceBreakdown
                );


        String title =
                "Cost: " + price;


        int contentWidth =
                font.width(title);


        for (CurrencyAmount amount : breakdown) {

            ItemStack stack =
                    new ItemStack(
                            amount.item()
                    );

            String countText =
                    amount.count() + "x";


            int rowWidth =
                    16
                            + 5
                            + font.width(countText)
                            + 4
                            + font.width(
                                    stack.getHoverName()
                            );


            contentWidth =
                    Math.max(
                            contentWidth,
                            rowWidth
                    );
        }


        int padding =
                6;

        int rowHeight =
                20;

        int boxWidth =
                contentWidth
                        + padding * 2;


        int boxHeight;

        if (price > 0
                && breakdown.isEmpty()) {

            boxHeight =
                    34;

        } else {

            boxHeight =
                    18
                            + breakdown.size()
                            * rowHeight
                            + padding;
        }


        // Place the popup below and to the right of the cursor.
        int boxX =
                mouseX + 12;

        int boxY =
                mouseY + 8;


        // Keep the popup within the screen.
        if (boxX + boxWidth
                > screenWidth - 4) {

            boxX =
                    mouseX
                            - boxWidth
                            - 12;
        }


        if (boxY + boxHeight
                > screenHeight - 4) {

            boxY =
                    screenHeight
                            - boxHeight
                            - 4;
        }


        guiGraphics.fill(
                boxX,
                boxY,
                boxX + boxWidth,
                boxY + boxHeight,
                0xF0181818
        );


        // Draw the border.
        int borderColor =
                0xFF666666;


        guiGraphics.fill(
                boxX,
                boxY,
                boxX + boxWidth,
                boxY + 1,
                borderColor
        );

        guiGraphics.fill(
                boxX,
                boxY + boxHeight - 1,
                boxX + boxWidth,
                boxY + boxHeight,
                borderColor
        );

        guiGraphics.fill(
                boxX,
                boxY,
                boxX + 1,
                boxY + boxHeight,
                borderColor
        );

        guiGraphics.fill(
                boxX + boxWidth - 1,
                boxY,
                boxX + boxWidth,
                boxY + boxHeight,
                borderColor
        );


        // Draw the price heading.
        guiGraphics.drawString(
                font,
                title,
                boxX + padding,
                boxY + padding,
                0xFFD86B,
                false
        );


        // The configured currencies cannot represent this exact price.
        if (price > 0
                && breakdown.isEmpty()) {

            guiGraphics.drawString(
                    font,
                    "Cannot make exact cost",
                    boxX + padding,
                    boxY + 19,
                    0xFFFF7777,
                    false
            );

            return;
        }


        int rowY =
                boxY + 18;


        for (CurrencyAmount amount : breakdown) {

            ItemStack stack =
                    new ItemStack(
                            amount.item()
                    );


            guiGraphics.renderItem(
                    stack,
                    boxX + padding,
                    rowY
            );


            String countText =
                    amount.count() + "x";

            int textX =
                    boxX
                            + padding
                            + 21;


            guiGraphics.drawString(
                    font,
                    countText,
                    textX,
                    rowY + 4,
                    0xFFFFFF,
                    false
            );


            guiGraphics.drawString(
                    font,
                    stack.getHoverName(),
                    textX
                            + font.width(
                                    countText
                            )
                            + 4,
                    rowY + 4,
                    0xFFAAAAAA,
                    false
            );


            rowY +=
                    rowHeight;
        }
    }
}