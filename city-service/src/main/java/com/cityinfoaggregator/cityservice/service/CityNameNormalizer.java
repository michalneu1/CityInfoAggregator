package com.cityinfoaggregator.cityservice.service;

import com.ibm.icu.text.Transliterator;
import org.apache.commons.text.similarity.JaroWinklerSimilarity;
import org.springframework.stereotype.Component;

import java.text.Normalizer;

@Component
public class CityNameNormalizer {

    private static final String TO_LOWERCASE_ASCII = "Any-Latin; Latin-ASCII; Lower";

    private final Transliterator transliterator = Transliterator.getInstance(TO_LOWERCASE_ASCII);
    private final JaroWinklerSimilarity jaroWinkler = new JaroWinklerSimilarity();

    // Trims the name, collapses repeated spaces and unifies Unicode form, keeps case and accents
    public String clean(String name) {
        return Normalizer.normalize(name, Normalizer.Form.NFC).strip().replaceAll("\\s+", " ");
    }

    // Converts the name to lowercase ASCII, e.g. Kraków to krakow
    public String transliterate(String name) {
        return transliterator.transliterate(clean(name));
    }

    // Compares two names despite typos, from 0.0 (different) to 1.0 (same)
    public double similarity(String first, String second) {
        return jaroWinkler.apply(transliterate(first), transliterate(second));
    }
}
