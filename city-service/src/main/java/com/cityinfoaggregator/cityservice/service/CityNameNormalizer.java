package com.cityinfoaggregator.cityservice.service;

import com.ibm.icu.text.Transliterator;
import org.apache.commons.text.similarity.JaroWinklerSimilarity;
import org.springframework.stereotype.Component;

import java.text.Normalizer;

@Component
public class CityNameNormalizer {

    private final Transliterator transliterator = Transliterator.getInstance("Any-Latin; Latin-ASCII; Lower");
    private final JaroWinklerSimilarity jaroWinkler = new JaroWinklerSimilarity();

    public String clean(String name) {
        return Normalizer.normalize(name, Normalizer.Form.NFC).strip().replaceAll("\\s+", " ");
    }

    public String transliterate(String name) {
        return transliterator.transliterate(clean(name));
    }

    public double similarity(String first, String second) {
        return jaroWinkler.apply(transliterate(first), transliterate(second));
    }
}
