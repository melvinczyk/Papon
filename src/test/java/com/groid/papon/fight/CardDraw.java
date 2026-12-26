package com.groid.papon.fight;

import com.google.gson.Gson;
import com.groid.papon.client.TitleCard;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Every piece of every title card on every tick, for tools/title_preview.py. */
public final class CardDraw {
    public static void main(String[] a) throws Exception {
        Map<String, Object> out = new LinkedHashMap<>();
        for (String card : List.of("chef", "coliseo", "siempre", "guardian")) {
            List<Object> ticks = new ArrayList<>();
            for (int t = 0; t < TitleCard.LENGTH.get(card); t++) ticks.add(Map.of("height", TitleCard.height(card), "shade", TitleCard.shade(card, t + 0.5F), "scale", TitleCard.scale(card, 1280), "pieces", TitleCard.at(card, t + 0.5F)));
            out.put(card, ticks);
        }
        Files.writeString(Path.of("build/fight/cards.json"), new Gson().toJson(out));
    }
}
