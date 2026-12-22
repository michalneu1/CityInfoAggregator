package com.cityinfoaggregator.cityservice.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.assertj.core.api.Assertions.assertThat;

class CityNameNormalizerTest {

    private final CityNameNormalizer normalizer = new CityNameNormalizer();

    @Test
    void clean_extraWhitespace_removesIt() {
        assertThat(normalizer.clean("  Nowy \t Sącz ")).isEqualTo("Nowy Sącz");
    }

    @ParameterizedTest
    @CsvSource({"Łódź,lodz", "Kraków,krakow", "Москва,moskva", "München,munchen"})
    void transliterate_nonAsciiName_returnsLowercaseAscii(String name, String expected) {
        assertThat(normalizer.transliterate(name)).isEqualTo(expected);
    }

    @ParameterizedTest
    @CsvSource({"Krakkow,Kraków", "Warszwa,Warszawa", "Gdnask,Gdańsk", "Wroclav,Wrocław", "Berlni,Berlin"})
    void similarity_typoInName_isAtLeastThreshold(String query, String name) {
        assertThat(normalizer.similarity(query, name)).isGreaterThanOrEqualTo(0.93);
    }

    @ParameterizedTest
    @CsvSource({"Niemcy,Niemcza", "Polska,Polska Wieś", "Niemcy,Niamey"})
    void similarity_differentPlace_isBelowThreshold(String query, String name) {
        assertThat(normalizer.similarity(query, name)).isLessThan(0.93);
    }
}
