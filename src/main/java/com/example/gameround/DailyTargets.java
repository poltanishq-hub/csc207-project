package com.example.gameround;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/** Stable image IDs from the MapillaryJS documentation examples (github.com/mapillary/mapillary-js/doc). */
public final class DailyTargets {
    private static final List<String> IMAGES = List.of(
            "1088588038329507", "1089584541525002", "1155477361601810", "1182252392217616",
            "1211723002580553", "136571571843306", "1370255906687696", "147617667372938",
            "177438650974210", "178975760792906", "180590873926215", "205776974704285",
            "210400870916819", "2873697312943603", "298096478644828", "300943088210479",
            "3044480469113592", "340458257702273", "3748064795322267", "380382436545748",
            "4165984473444513", "524779645570864", "578479680210256", "759648058043947",
            "812898706331239", "821390568809272", "883055565889162", "994660037983256");

    private DailyTargets() { }

    public static List<String> forDate(LocalDate date) {
        List<String> images = new ArrayList<>(IMAGES);
        Collections.shuffle(images, new Random(date.toEpochDay()));
        return List.copyOf(images.subList(0, 5));
    }
}
